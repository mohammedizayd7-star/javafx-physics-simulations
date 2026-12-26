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

public class collisonsimonrope extends Application {

    // ============================= Vec2 =============================
    static class Vec2 {
        double x, y;

        Vec2(double x, double y) { this.x = x; this.y = y; }

        Vec2(Vec2 v) { this.x = v.x; this.y = v.y; }

        Vec2 add(Vec2 v) { return new Vec2(x + v.x, y + v.y); }
        Vec2 sub(Vec2 v) { return new Vec2(x - v.x, y - v.y); }
        Vec2 scale(double s) { return new Vec2(x * s, y * s); }

        void addInplace(Vec2 v) { x += v.x; y += v.y; }
        void subInplace(Vec2 v) { x -= v.x; y -= v.y; }

        double length() { return Math.sqrt(x * x + y * y); }

        void set(double nx, double ny) { x = nx; y = ny; }
    }

    // ============================= Particle =============================
    static class VerletParticle {
        Vec2 position;
        Vec2 prevposition;
        Vec2 accelaration;

        VerletParticle(double x, double y) {
            position = new Vec2(x, y);
            prevposition = new Vec2(x, y);
            accelaration = new Vec2(0, 0);
        }

        void addForce(Vec2 f) { accelaration.addInplace(f); }

        void update(double dt) {
            Vec2 temp = new Vec2(position);
            Vec2 displacement = position.sub(prevposition);

            // FIX: apply displacement (you forgot this)
            position.addInplace(displacement);
            position.addInplace(accelaration.scale(dt * dt));

            prevposition = temp;
            accelaration.set(0, 0);
        }
    }

    // ============================= Constraint =============================
    static class Constraints {
        VerletParticle p1, p2;
        double restlength;

        Constraints(VerletParticle p1, VerletParticle p2, double restlength) {
            this.p1 = p1;
            this.p2 = p2;
            this.restlength = restlength;
        }

        void satisfy() {
            Vec2 delta = p2.position.sub(p1.position);
            Vec2 prevDelta = p2.prevposition.sub(p1.prevposition);

            double dist = delta.length();
            if (dist < 1e-6) return;

            double diff = (dist - restlength) / dist;
            Vec2 correction = delta.scale(0.5 * diff);

            p1.position.addInplace(correction);
            p2.position.subInplace(correction);

            // ------------------ Anti Flip ------------------
            double dot = delta.x * prevDelta.x + delta.y * prevDelta.y;
            if (dot < 0) {
                double mx = (p1.position.x + p2.position.x) * 0.5;
                double my = (p1.position.y + p2.position.y) * 0.5;

                Vec2 dir = new Vec2(delta.x / dist, delta.y / dist);
                double half = restlength * 0.5;

                p1.position.set(mx - dir.x * half, my - dir.y * half);
                p2.position.set(mx + dir.x * half, my + dir.y * half);
            }
        }
    }

    // ============================= Simulation Data =============================
    ArrayList<VerletParticle> particles = new ArrayList<>();
    ArrayList<Constraints> constraints = new ArrayList<>();

    int grabbedIndex = -1;
    int hoveredIndex = -1;
    boolean isDragging = false;
    Vec2 mousepos = new Vec2(0, 0);

    // ============================= START =============================
    @Override
    public void start(Stage stage) {

        Canvas canvas = new Canvas(900, 900);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        createRope();

        // ------------------ Hover ------------------
        canvas.setOnMouseMoved(e -> {
            mousepos.set(e.getX(), e.getY());
            hoveredIndex = -1;

            for (int i = 0; i < particles.size(); i++) {
                if (distance(e.getX(), e.getY(),
                        particles.get(i).position.x, particles.get(i).position.y) < 14) {
                    hoveredIndex = i;
                    break;
                }
            }
        });

        // ------------------ Press ------------------
        canvas.setOnMousePressed(e -> {
            mousepos.set(e.getX(), e.getY());
            grabbedIndex = -1;

            for (int i = 1; i < particles.size() - 1; i++) {
                if (distance(e.getX(), e.getY(),
                        particles.get(i).position.x,
                        particles.get(i).position.y) < 14) {
                    grabbedIndex = i;
                    isDragging = true;
                    break;
                }
            }
        });

        canvas.setOnMouseDragged(e -> mousepos.set(e.getX(), e.getY()));
        canvas.setOnMouseReleased(e -> { grabbedIndex = -1; isDragging = false; });

        // ------------------ Loop ------------------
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
        stage.setTitle("Advanced Verlet Rope Simulation");
        stage.show();
    }

    // ============================= Create Rope =============================
    void createRope() {
        int count = 20;
        double startX = 450;
        double startY = 150;
        double spacing = 25;

        for (int i = 0; i < count; i++) {
            particles.add(new VerletParticle(startX, startY + i * spacing));

            if (i > 0) {
                constraints.add(new Constraints(
                        particles.get(i - 1),
                        particles.get(i),
                        spacing
                ));
            }
        }

        // 🔵 FIXED TOP ANCHOR
        particles.get(0).position.set(450,150);
        particles.get(0).prevposition.set(450,150);


    }

    // ============================= Simulate =============================
    void simulate(double dt) {

        // Apply gravity only to NON anchors
        for (int i = 1; i < particles.size() - 1; i++) {
            particles.get(i).addForce(new Vec2(0, 300));
        }

        // Verlet movement
        for (VerletParticle p : particles) p.update(dt);

        // Dragging
        if (isDragging && grabbedIndex != -1) {
            VerletParticle p = particles.get(grabbedIndex);
            Vec2 toMouse = new Vec2(mousepos.x - p.position.x, mousepos.y - p.position.y);
            p.position.addInplace(toMouse.scale(0.45));
        }

        // Constraints
        for (int j = 0; j < 20; j++) {
            for (Constraints c : constraints) c.satisfy();
        }

        // Re-fix anchors (VERY important)
        particles.get(0).position.set(450,150);
        particles.get(0).prevposition.set(450,150);

       ;
    }

    // ============================= Draw =============================
    void draw(GraphicsContext gc) {
        gc.clearRect(0, 0, 900, 900);

        gc.setStroke(Color.GRAY);
        gc.setLineWidth(3);

        // Draw constraint lines + chain links
        for (int i = 0; i < constraints.size(); i++) {
            Constraints c = constraints.get(i);

            double x1 = c.p1.position.x;
            double y1 = c.p1.position.y;
            double x2 = c.p2.position.x;
            double y2 = c.p2.position.y;

            gc.strokeLine(x1, y1, x2, y2);

            double dx = x2 - x1;
            double dy = y2 - y1;
            double dist = Math.hypot(dx, dy);
            if (dist < 1e-3) continue;

            double mx = (x1 + x2) * 0.5;
            double my = (y1 + y2) * 0.5;
            double angle = Math.atan2(dy, dx);

            if ((i % 2) == 1) angle += Math.PI / 2;

            double linkLength = c.restlength * 0.96;
            double linkWidth = Math.max(6, c.restlength * 0.22);

            gc.save();
            gc.translate(mx, my);
            gc.rotate(Math.toDegrees(angle));

            gc.setFill(Color.web("#d9d9d9"));
            gc.fillOval(-linkLength/2, -linkWidth/2, linkLength, linkWidth);

            gc.setStroke(Color.web("#6f6f6f"));
            gc.setLineWidth(2);
            gc.strokeOval(-linkLength/2, -linkWidth/2, linkLength, linkWidth);

            gc.restore();
        }

        // Hover indicator
        if (hoveredIndex != -1) {
            gc.setFill(Color.GREEN);
            VerletParticle hp = particles.get(hoveredIndex);
            gc.fillOval(hp.position.x - 6, hp.position.y - 6, 12, 12);
        }

        // Drag indicator
        if (grabbedIndex != -1) {
            gc.setFill(Color.ORANGE);
            VerletParticle gp = particles.get(grabbedIndex);
            gc.fillOval(gp.position.x - 8, gp.position.y - 8, 16, 16);
        }

        // Anchors
        gc.setFill(Color.BLUE);
        gc.fillOval(particles.get(0).position.x - 6, particles.get(0).position.y - 6, 12, 12);
        gc.fillOval(
                particles.get(particles.size()-1).position.x - 6,
                particles.get(particles.size()-1).position.y - 6,
                12, 12
        );
    }

    double distance(double x1, double y1, double x2, double y2) {
        return Math.sqrt((	x2 - x1)*(x2 - x1) + (y2 - y1)*(y2 - y1));
    }

    public static void main(String[] args) {
        launch(args);
    }
}
