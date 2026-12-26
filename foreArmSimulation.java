import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import java.util.ArrayList;

public class foreArmSimulation extends Application {

    // ================= VECTOR =================
    static class Vec2 {
        double x, y;
        Vec2(double x, double y) { this.x = x; this.y = y; }
        Vec2(Vec2 v) { this.x = v.x; this.y = v.y; }

        Vec2 sub(Vec2 v) { return new Vec2(x - v.x, y - v.y); }
        Vec2 scale(double s) { return new Vec2(x * s, y * s); }
        void addInplace(Vec2 v) { x += v.x; y += v.y; }

        double length() { return Math.sqrt(x*x + y*y); }


    }

    // ================= VERLET PARTICLE =================
    static class VerletParticle {
        Vec2 pos;
        Vec2 prev;
        Vec2 acc = new Vec2(0,0);
        double mass = 1.0;

        VerletParticle(double x, double y) {
            pos = new Vec2(x, y);
            prev = new Vec2(x, y);
        }

        void addForce(Vec2 f) {
            acc.addInplace(new Vec2(f.x / mass, f.y / mass));
        }

        void update(double dt) {
            Vec2 temp = new Vec2(pos);
            Vec2 vel = pos.sub(prev).scale(0.999); // damping

            pos.addInplace(vel);
            pos.addInplace(acc.scale(dt * dt));

            prev = temp;
            acc.x = acc.y = 0;
        }
    }

    // ================= DISTANCE CONSTRAINT (BONE) =================
    static class DistanceConstraint {
        VerletParticle a, b;
        double rest;

        DistanceConstraint(VerletParticle a, VerletParticle b, double rest) {
            this.a = a;
            this.b = b;
            this.rest = rest;
        }

        void satisfy() {
            Vec2 d = b.pos.sub(a.pos);
            double len = d.length();
            if (len < 1e-8) return;

            double diff = (len - rest) / len;
            Vec2 corr = d.scale(0.5 * diff);

            a.pos.addInplace(corr);
            b.pos.addInplace(corr.scale(-1));
        }
    }
    static class MuscleConstraint {
        VerletParticle a, b;
        double rest;
        double compliance = 5e-3;

        double lambda = 0;

        MuscleConstraint(VerletParticle a, VerletParticle b, double rest) {
            this.a = a;
            this.b = b;
            this.rest = rest;
        }

        void satisfy(double dt) {
            Vec2 d = b.pos.sub(a.pos);
            double len = d.length();
            if (len < 1e-8) return;

            double C = len - rest;
            if (C <= 0) return; // muscle only pulls

            Vec2 gradA = d.scale(-1.0 / len);
            Vec2 gradB = d.scale( 1.0 / len);

            double wA = 1.0 / a.mass;
            double wB = 1.0 / b.mass;

            double alpha = compliance / (dt * dt);
            double denom = wA + wB + alpha;

            double dlambda = -(C + alpha * lambda) / denom;
            lambda += dlambda;

            a.pos.addInplace(gradA.scale(wA * dlambda));
            b.pos.addInplace(gradB.scale(wB * dlambda));
        }
    }
    MuscleConstraint biceps;


    // ================= WORLD =================
    ArrayList<VerletParticle> particles = new ArrayList<>();
    ArrayList<DistanceConstraint> bones = new ArrayList<>();

    VerletParticle shoulder, elbow, wrist;
    // ---------------- INTERACTION ----------------
    boolean draggingWrist = false;
    Vec2 mousePos = new Vec2(0, 0);


    // ================= CREATE SKELETON =================
    void createSkeleton() {

        double upperArm = 120;
        double foreArm  = 120;

        shoulder = new VerletParticle(450, 200);
        elbow    = new VerletParticle(450, 200 + upperArm);
        wrist    = new VerletParticle(450, 200 + upperArm + foreArm);

        particles.add(shoulder);
        particles.add(elbow);
        particles.add(wrist);

        bones.add(new DistanceConstraint(shoulder, elbow, upperArm));
        bones.add(new DistanceConstraint(elbow, wrist, foreArm));
        // --- BICEPS ATTACHMENTS (front side) ---
        VerletParticle upperAttach = new VerletParticle(
                elbow.pos.x - 15, elbow.pos.y - 25
        );

        VerletParticle lowerAttach = new VerletParticle(
                elbow.pos.x - 15, elbow.pos.y + 25
        );

        particles.add(upperAttach);
        particles.add(lowerAttach);

// lock attachments to bones
        bones.add(new DistanceConstraint(upperAttach, shoulder, 25));
        bones.add(new DistanceConstraint(lowerAttach, wrist, 25));

// create muscle
        double restLen = upperAttach.pos.sub(lowerAttach.pos).length();
        biceps = new MuscleConstraint(upperAttach, lowerAttach, restLen);

    }

    // ================= SIMULATION =================
    void simulate(double dt) {

        // gravity
        for (int i = 1; i < particles.size(); i++) {
            particles.get(i).addForce(new Vec2(0, 800));
        }

        // integrate
        for (VerletParticle p : particles)
            p.update(dt);
        if (draggingWrist) {
            wrist.pos.x = mousePos.x;
            wrist.pos.y = mousePos.y;
            wrist.prev.x = mousePos.x;
            wrist.prev.y = mousePos.y;
        }

        // Biceps contraction
        double targetRest = 60;
        biceps.rest += (targetRest - biceps.rest) * 0.05;


        // satisfy bones (iterate for rigidity)
        for (int i = 0; i < 18; i++)
            for (DistanceConstraint b : bones)
                b.satisfy();
        biceps.lambda = 0;

        for (int i = 0; i < 10; i++) {
            for (DistanceConstraint b : bones)
                b.satisfy();

            biceps.satisfy(dt);

        }


        // pin shoulder (IMMOVABLE)
        shoulder.pos.x = 450;
        shoulder.pos.y = 200;
        shoulder.prev.x = 450;
        shoulder.prev.y = 200;


    }

    // ================= DRAW =================
    void draw(GraphicsContext g) {
        g.clearRect(0, 0, 900, 900);

        // bones
        g.setStroke(Color.GRAY);
        g.setLineWidth(5);
        for (DistanceConstraint b : bones) {
            g.strokeLine(
                    b.a.pos.x, b.a.pos.y,
                    b.b.pos.x, b.b.pos.y
            );
        }

        // joints
        g.setFill(Color.BLACK);
        for (VerletParticle p : particles) {
            g.fillOval(p.pos.x - 6, p.pos.y - 6, 12, 12);
        }
    }

    // ================= START =================
    @Override
    public void start(Stage stage) {
        Canvas canvas = new Canvas(900, 900);
        GraphicsContext gc = canvas.getGraphicsContext2D();
        createSkeleton();
        canvas.setOnMousePressed(e -> {
            mousePos.x = e.getX();
            mousePos.y = e.getY();

            double dx = wrist.pos.x - mousePos.x;
            double dy = wrist.pos.y - mousePos.y;

            if (Math.sqrt(dx*dx + dy*dy) < 15) {
                draggingWrist = true;
            }
        });

        canvas.setOnMouseDragged(e -> {
            mousePos.x = e.getX();
            mousePos.y = e.getY();
        });

        canvas.setOnMouseReleased(e -> {
            draggingWrist = false;
        });




        AnimationTimer timer = new AnimationTimer() {
            long prev = 0;
            @Override
            public void handle(long now) {
                if (prev == 0) { prev = now; return; }
                double dt = (now - prev) * 1e-9;
                prev = now;

                simulate(dt);
                draw(gc);
            }
        };
        timer.start();

        stage.setScene(new Scene(new StackPane(canvas)));
        stage.setTitle("Forearm Skeleton (No Muscles)");
        stage.show();

    }


    public static void main(String[] args) {
        launch(args);
    }
}
