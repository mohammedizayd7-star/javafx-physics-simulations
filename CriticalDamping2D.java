import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

public class CriticalDamping2D extends Application {

    double x = 400, y = 300; // position
    double vx = 0, vy = 0;   // velocities

    double k = 8;            // spring stiffness
    double mass = 1;         // mass
    double c = 2 * Math.sqrt(k * mass); // critical damping

    double targetX = 400, targetY = 300; // mouse.

    long lastTime = System.nanoTime();

    @Override
    public void start(Stage stage) {
        Canvas canvas = new Canvas(800, 600);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        canvas.setOnMouseMoved(e -> {
            targetX = e.getX();
            targetY = e.getY();
        });

        new AnimationTimer() {
            @Override
            public void handle(long now) {

                double dt = (now - lastTime) / 1e9;
                lastTime = now;
                if (dt > 0.05) dt = 0.05;

                // x-axis spring & damping
                double stretchX = x - targetX;
                double springForceX = -k * stretchX;
                double dampingForceX = -c * vx;
                double ax = (springForceX + dampingForceX) / mass;
                vx += ax * dt;
                x += vx * dt;

                // y-axis spring & damping
                double stretchY = y - targetY;
                double springForceY = -k * stretchY;
                double dampingForceY = -c * vy;
                double ay = (springForceY + dampingForceY) / mass;
                vy += ay * dt;
                y += vy * dt;

                // draw
                gc.setFill(Color.BLACK);
                gc.fillRect(0, 0, 800, 600);

                gc.setFill(Color.YELLOW);
                gc.fillOval(targetX - 6, targetY - 6, 12, 12);

                gc.setStroke(Color.GRAY);
                gc.strokeLine(targetX, targetY, x, y);

                gc.setFill(Color.CYAN);
                gc.fillOval(x - 14, y - 14, 28, 28);
            }
        }.start();

        stage.setScene(new Scene(new StackPane(canvas)));
        stage.setTitle("2D Critical Damping Follow");
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}
