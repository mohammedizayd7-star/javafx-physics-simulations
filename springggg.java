import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.MouseEvent;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

public class springggg extends Application {

    // Anchor position
    double anchorX = 400;
    double anchorY = 300;

    // Mass position
    double x = 550;
    double y = 300;

    // Velocity
    double vx = 0;
    double vy = 0;

    // Acceleration
    double ax = 0;
    double ay = 0;

    // Physics parameters
    double k = 40;          // spring stiffness
    double damping = 5;     // damping coefficient
    double restLength = 150;
    double mass = 1.0;

    boolean dragging = false;
    boolean unstableMode = false;

    @Override
    public void start(Stage stage) {

        Canvas canvas = new Canvas(800, 600);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        // Mouse press: start dragging if close to mass
        canvas.setOnMousePressed(e -> {
            double dx = e.getX() - x;
            double dy = e.getY() - y;

            if (Math.hypot(dx, dy) < 25) {
                dragging = true;
                vx = vy = 0; // Reset velocity when grabbing
            }
        });

        // Mouse drag: move mass directly
        canvas.setOnMouseDragged(e -> {
            if (dragging) {
                x = e.getX();
                y = e.getY();
                vx = vy = 0;  // Reset velocity for smooth release
            }
        });

        // Mouse release: resume physics simulation
        canvas.setOnMouseReleased(e -> dragging = false);

        // Right click: toggle unstable mode
        canvas.addEventFilter(MouseEvent.MOUSE_CLICKED, e -> {
            if (e.isSecondaryButtonDown()) {
                unstableMode = !unstableMode;
            }
        });

        AnimationTimer loop = new AnimationTimer() {
            long prevTime = 0;

            @Override
            public void handle(long now) {

                if (prevTime == 0) {
                    prevTime = now;
                    return;
                }

                // dt in seconds
                double dt = (now - prevTime) * 1e-9;
                prevTime = now;

                if (unstableMode) {
                    dt = 1.0;    // HUGE dt to force instability
                }

                physicsStep(dt);
                draw(gc);
            }
        };

        loop.start();

        stage.setScene(new Scene(new javafx.scene.layout.StackPane(canvas)));
        stage.setTitle("2D Spring Simulation - Stable vs Unstable");
        stage.show();
    }

    void physicsStep(double dt) {

        if (!dragging) {

            // Determine spring direction
            double dx = x - anchorX;
            double dy = y - anchorY;

            double length = Math.sqrt(dx * dx + dy * dy);

            // Avoid division by zero
            if (length < 0.0001)
                length = 0.0001;

            double stretch = length - restLength;

            // Normalize direction vector
            double ux = dx / length;
            double uy = dy / length;

            // Spring force (Hooke's Law)
            double kUse = k;
            double dampingUse = damping;

            // If unstable mode, modify parameters
            if (unstableMode) {
                kUse = k * 10;       // huge stiffness
                dampingUse = 0;      // no damping
            }

            double Fx = -kUse * stretch * ux;
            double Fy = -kUse * stretch * uy;

            // Damping force
            Fx += -dampingUse * vx;
            Fy += -dampingUse * vy;

            // Acceleration
            ax = Fx / mass;
            ay = Fy / mass;

            // Velocity update
            vx += ax * dt;
            vy += ay * dt;

            // Position update
            x += vx * dt;
            y += vy * dt;
        }
    }

    void draw(GraphicsContext gc) {
        gc.clearRect(0, 0, 800, 600);

        // Draw anchor
        gc.setFill(Color.BLACK);
        gc.fillOval(anchorX - 5, anchorY - 5, 10, 10);

        // Draw spring
        gc.setStroke(Color.GRAY);
        gc.setLineWidth(3);
        gc.strokeLine(anchorX, anchorY, x, y);

        // Draw mass
        gc.setFill(Color.RED);
        gc.fillOval(x - 20, y - 20, 40, 40);

        // Draw text info
        gc.setFill(unstableMode ? Color.RED : Color.GREEN);
        gc.fillText(unstableMode ? "UNSTABLE MODE (dt = 1s)"
                : "STABLE MODE (real dt)", 20, 20);
    }

    public static void main(String[] args) {
        launch();
    }
}
