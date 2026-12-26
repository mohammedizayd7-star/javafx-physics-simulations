import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import java.util.ArrayList;

public class RopeSimulation extends Application {

    // =============================
    // Vec2 class
    // =============================
    static class Vec2 {
        double x, y;

        Vec2(double x, double y) { this.x = x; this.y = y; }
        Vec2(Vec2 v) { this.x = v.x; this.y = v.y; }

        Vec2 add(Vec2 v) { return new Vec2(x + v.x, y + v.y); }
        Vec2 sub(Vec2 v) { return new Vec2(x - v.x, y - v.y); }
        Vec2 scale(double s) { return new Vec2(x * s, y * s); }

        void addInPlace(Vec2 v) { x += v.x; y += v.y; }
        void subInPlace(Vec2 v) { x -= v.x; y -= v.y; }

        double length() { return Math.sqrt(x*x + y*y); }

        void set(double nx, double ny) { x = nx; y = ny; }
    }

    // =============================
    // Verlet particle
    // =============================
    static class VerletParticle {
        Vec2 position;
        Vec2 prevPosition;
        Vec2 acceleration;

        VerletParticle(double x, double y) {
            position = new Vec2(x, y);
            prevPosition = new Vec2(x, y);
            acceleration = new Vec2(0, 0);
        }

        void addForce(Vec2 f) {
            acceleration.addInPlace(f);
        }

        void update(double dt) {
            Vec2 temp = new Vec2(position);

            Vec2 displacement = position.sub(prevPosition).scale(0.90);//damping factor

            position.addInPlace(displacement);
            position.addInPlace(acceleration.scale(dt * dt));

            prevPosition = temp;
            acceleration.set(0, 0);
        }
    }

    // =============================
    // Distance Constraint
    // =============================
    static class DistanceConstraint {
        VerletParticle p1, p2;
        double restLength;

        DistanceConstraint(VerletParticle p1, VerletParticle p2, double restLength) {
            this.p1 = p1;
            this.p2 = p2;
            this.restLength = restLength;
        }

        void satisfy() {
            Vec2 delta = p2.position.sub(p1.position);
            double dist = delta.length();

            if (dist < 1e-6) return;

            double diff = (dist - restLength) / dist;

            Vec2 correction = delta.scale(0.5 * diff);

            p1.position.addInPlace(correction);
            p2.position.subInPlace(correction);
        }
    }

    // =============================
    // Rope data
    // =============================
    ArrayList<VerletParticle> particles = new ArrayList<>();
    ArrayList<DistanceConstraint> constraints = new ArrayList<>();

    int grabbedIndex = -1;

    @Override
    public void start(Stage stage) {

        Canvas canvas = new Canvas(900, 900);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        createRope();

        // ---------------------------
        // Mouse grabbing
        // ---------------------------
        canvas.setOnMousePressed(e -> {
            for (int i = 0; i < particles.size(); i++) {
                if (distance(e.getX(), e.getY(),
                        particles.get(i).position.x,
                        particles.get(i).position.y) < 14) {
                    grabbedIndex = i;
                    break;
                }
            }
        });

        canvas.setOnMouseDragged(e -> {
            if (grabbedIndex != -1) {
                VerletParticle p = particles.get(grabbedIndex);
                p.position.set(e.getX(), e.getY());
                p.prevPosition.set(e.getX(), e.getY());  // FIX for 'stability
            }
        });

        canvas.setOnMouseReleased(e -> grabbedIndex = -1);

        // ---------------------------
        // Main Loop
        // ---------------------------
        AnimationTimer timer = new AnimationTimer() {
            long prev = 0;

            @Override
            public void handle(long now) {
                if (prev == 0) {
                    prev = now;
                    return;
                }

                double dt = (now - prev) * 1e-9;
                prev = now;

                simulate(dt, gc);
            }
        };

        timer.start();

        stage.setScene(new Scene(new StackPane(canvas)));
        stage.setTitle("Fixed Verlet Rope Simulation");
        stage.show();
    }

    // =============================
    // Create Rope
    // =============================
    void createRope() {
        int count = 20;
        double startX = 450;
        double startY = 150;   // LOWER so rope doesn’t instantly fall out
        double spacing = 25;

        for (int i = 0; i < count; i++) {
            particles.add(new VerletParticle(startX, startY + i * spacing));

            if (i > 0) {
                constraints.add(new DistanceConstraint(
                        particles.get(i - 1),
                        particles.get(i),
                        spacing
                ));
            }
        }
    }

    // =============================
    // Physics simulation
    // =============================
    void simulate(double dt, GraphicsContext gc) {

        // 1 — Gravity (reduced from 900 to 300 for stability)
        for (int i = 1; i < particles.size()-1; i++) {
            particles.get(i).addForce(new Vec2(0, 900));
        }

        // 2 — Verlet integrate
        for (VerletParticle p : particles) {
            p.update(dt);
        }

        // 3 — Fix first particle (anchor)
        particles.get(0).position.set(450,150);
        particles.get(0).prevPosition.set(450,150);


        // 4 — Constraint solving (more iterations = stiffer rope)
        for (int i = 0; i < 25; i++) {
            for (DistanceConstraint c : constraints) {
                c.satisfy();
            }
        }
        // 5 — Draw rope
        draw(gc);
    }

    void draw(GraphicsContext gc) {
        gc.setFill(Color.BLACK);
        gc.fillRect(0, 0, 900, 900);

        gc.setStroke(Color.BLACK);
        gc.setLineWidth(3);

        for (DistanceConstraint c : constraints) {
            gc.strokeLine(
                    c.p1.position.x, c.p1.position.y,
                    c.p2.position.x, c.p2.position.y
            );
        }

        gc.setFill(Color.RED);
        for (VerletParticle p : particles) {
            gc.fillOval(p.position.x - 4, p.position.y - 4, 8, 8);
        }

        // anchor
        gc.setFill(Color.BLUE);
        gc.fillOval(particles.get(0).position.x - 6, particles.get(0).position.y - 6, 12, 12);
    }

    double distance(double x1, double y1, double x2, double y2) {
        return Math.sqrt((x2 - x1)*(x2 - x1) + (y2 - y1)*(y2 - y1));
    }

    public static void main(String[] args) {
        launch(args);
    }
}
