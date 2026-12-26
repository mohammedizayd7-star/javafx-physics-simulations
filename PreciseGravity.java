import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
public class PreciseGravity extends Application {

    double mouseX = 300, mouseY = 200;
    double ballX = 300, ballY = 200;
    double vx = 0, vy = 0;
    double gravity = 0.25;        // constant gravity force
    double airDrag = 0.005;       // realistic air resistance
    double pullStrength = 0.024;  // attraction force toward mouse
    double bounceFactor = 0.40;   // inelastic bounce like leather ball

    double radius = 20;
    int width = 600, height = 400;
    long lastTime = System.nanoTime(); // store time of last frame
    @Override
    public void start(Stage stage) {
        Canvas canvas = new Canvas(width, height);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        canvas.setOnMouseMoved(e -> {
            mouseX = e.getX();
            mouseY = e.getY();
        });
        new AnimationTimer() {
            @Override
            public void handle(long now) {
                // ✅ calculate delta time (seconds)
                double dt = (now - lastTime) / 1e9;
                lastTime = now;

                // distance to mouse
                double dx = mouseX - ballX;
                double dy = mouseY - ballY;
                double dist = Math.sqrt(dx * dx + dy * dy);

                // normalize direction (unit vector)
                if (dist > 1) {
                    double ux = dx / dist;
                    double uy = dy / dist;

                    // apply gentle attraction toward mouse
                    vx += ux * pullStrength*30;
                    vy += uy * pullStrength*30;
                }

                // apply gravity
                vy += gravity*dt;

                // update position
                ballX += vx*dt;
                ballY += vy*dt;

                // apply realistic air drag
                vx -= vx * airDrag*dt;
                vy -= vy * airDrag*dt;

                // bounce bottom
                if (ballY + radius > height) {
                    ballY = height - radius;
                    vy = -vy * bounceFactor;
                }

                // bounce top
                if (ballY - radius < 0) {
                    ballY = radius;
                    vy = -vy * bounceFactor;
                }

                // bounce left
                if (ballX - radius < 0) {
                    ballX = radius;
                    vx = -vx * bounceFactor;
                }

                // bounce right
                if (ballX + radius > width) {
                    ballX = width - radius;
                    vx = -vx * bounceFactor;
                }

                // draw scene
                gc.setFill(Color.BLACK);
                gc.fillRect(0, 0, width, height);

                gc.setFill(Color.ORANGE);
                gc.fillOval(ballX - radius, ballY - radius, radius * 2, radius * 2);
            }
        }.start();

        stage.setScene(new Scene(new StackPane(canvas)));
        stage.setTitle("Realistic Leather Ball Physics");
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }

    }

