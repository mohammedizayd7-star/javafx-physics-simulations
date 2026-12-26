import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

public class SmoothCameraFollow extends Application {

    double camX = 0, camY = 0;
    double vx = 0, vy = 0;

    double k = 10;          // spring stiffness
    double mass = 1;
    double c = 2 * Math.sqrt(k * mass); // critical damping

    double targetX = 0, targetY = 0; // camera wants to go here (mouse world pos)
    long lastTime = System.nanoTime();

    @Override
    public void start(Stage stage) {

        int width = 800, height = 600;
        Canvas canvas = new Canvas(width, height);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        canvas.setOnMouseMoved(e -> {
            // convert mouse screen coords to world target
            targetX = camX + (e.getX() - width / 2);
            targetY = camY + (e.getY() - height / 2);
        });

        new AnimationTimer() {
            @Override
            public void handle(long now) {
                double dt = (now - lastTime) / 1e9;
                lastTime = now;
                if (dt > 0.05) dt = 0.05;

                // spring forces
                double dx = camX - targetX;
                double dy = camY - targetY;

                double fx = -k * dx - c * vx;
                double fy = -k * dy - c * vy;

                // update motion
                double ax = fx / mass;
                double ay = fy / mass;

                vx += ax * dt;
                vy += ay * dt;

                camX += vx * dt;
                camY += vy * dt;

                // DRAW
                gc.setFill(Color.BLACK);
                gc.fillRect(0, 0, width, height);

                // draw grid world
                gc.setStroke(Color.DARKGRAY);
                for (int i = -200000; i <= 200000; i += 100) {
                    double sx = i - camX + width / 2;
                    gc.strokeLine(sx, 0, sx, height);

                    double sy = i - camY + height / 2;
                    gc.strokeLine(0, sy, width, sy);
                }

                // draw camera target (mouse world point)
                double screenTargetX = targetX - camX + width / 2;
                double screenTargetY = targetY - camY + height / 2;

                gc.setFill(Color.YELLOW);
                gc.fillOval(screenTargetX - 5, screenTargetY - 5, 10, 10);

                // draw camera marker (world center)
                gc.setFill(Color.CYAN);
                gc.fillOval(width/2 - 8, height/2 - 8, 16, 16);
            }
        }.start();

        stage.setScene(new Scene(new StackPane(canvas)));
        stage.setTitle("Smooth Spring Camera Follow - Mouse Controlled");
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}
