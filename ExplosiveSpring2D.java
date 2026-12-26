import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.MouseButton;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

public class ExplosiveSpring2D extends Application {

    // Anchor
    double anchorX = 400;
    double anchorY = 300;

    // Mass position
    double x = 550, y = 300;

    // Velocity
    double vx = 0, vy = 0;

    // Acceleration
    double ax = 0, ay = 0;

    // Parameters
    double k = 40;
    double damping = 5;
    double restLength = 150;
    double mass = 1;

    boolean dragging = false;
    boolean unstableMode = false;

    @Override
    public void start(Stage stage) {

        Canvas canvas = new Canvas(800, 600);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        // Grab the mass
        canvas.setOnMousePressed(e -> {
            double dx = e.getX() - x;
            double dy = e.getY() - y;
            if (Math.hypot(dx, dy) < 25) {
                dragging = true;
                vx = vy = 0;
            }
        });

        // Drag mass around
        canvas.setOnMouseDragged(e -> {
            if (dragging) {
                x = e.getX();
                y = e.getY();
                vx = vy = 0;
            }
        });

        // Release
        canvas.setOnMouseReleased(e -> dragging = false);

        // ✅ Fixed right-click detection
        canvas.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.SECONDARY) {
                unstableMode = !unstableMode;
                System.out.println("UNSTABLE MODE = " + unstableMode);
            }
        });

        // Game loop
        AnimationTimer loop = new AnimationTimer() {
            long prevTime = 0;

            @Override
            public void handle(long now) {
                if (prevTime == 0) {
                    prevTime = now;
                    return;
                }

                double dt = (now - prevTime) * 1e-9;
                prevTime = now;

                physicsStep(dt);
                draw(gc);
            }
        };

        loop.start();

        stage.setScene(new Scene(new javafx.scene.layout.StackPane(canvas)));
        stage.setTitle("Visible Explosion Spring Simulation");
        stage.show();
    }

    void physicsStep(double dt) {
        if (dragging) return;

        // Distance and direction
        double dx = x - anchorX;
        double dy = y - anchorY;
        double length = Math.sqrt(dx * dx + dy * dy);

        if (length < 0.0001) length = 0.0001;

        double stretch = length - restLength;

        double ux = dx / length;
        double uy = dy / length;

        // Base parameters
        double kUse = k;
        double dampingUse = damping;
        double dtUse = dt;

        // ✅ Explosive unstable mode
        if (unstableMode) {
            kUse = 300;              // super stiff spring
            dampingUse = 0;          // no damping
            dtUse = 0.3;             // giant timestep

            // Inject extra energy to cause real blow-up
            vx += 150 * ux * dt;
            vy += 150 * uy * dt;
        }

        // Hooke + damping
        double Fx = -kUse * stretch * ux + (-dampingUse * vx);
        double Fy = -kUse * stretch * uy + (-dampingUse * vy);

        // Acceleration
        ax = Fx / mass;
        ay = Fy / mass;

        // Velocity update
        vx += ax * dtUse;
        vy += ay * dtUse;

        // Position update
        x += vx * dtUse;
        y += vy * dtUse;
    }

    void draw(GraphicsContext gc) {
        // Flash red background in unstable mode
        if (unstableMode) {
            gc.setFill(Color.rgb(255, 0, 0, 0.25));
            gc.fillRect(0, 0, 800, 600);
        } else {
            gc.clearRect(0, 0, 800, 600);
        }

        // Anchor
        gc.setFill(Color.BLACK);
        gc.fillOval(anchorX - 5, anchorY - 5, 10, 10);

        // Spring
        gc.setStroke(Color.GRAY);
        gc.setLineWidth(3);
        gc.strokeLine(anchorX, anchorY, x, y);

        // Mass
        gc.setFill(Color.RED);
        gc.fillOval(x - 20, y - 20, 40, 40);

        // Status
        gc.setFill(unstableMode ? Color.RED : Color.GREEN);
        gc.fillText(unstableMode ? "UNSTABLE MODE (dt=1.0) - WILL EXPLODE"
                        : "STABLE MODE (dt=real)",
                20, 20);
    }

    public static void main(String[] args) {
        launch();
    }
}
