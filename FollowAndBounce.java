import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

public class FollowAndBounce extends Application {
    double mouseX = 300, mouseY = 200;
    double ballX = 300, ballY = 200;
    double vx = 0, vy = 0;

    double spring = 0.05;     // pull strength toward mouse
    double damping = 0.7;
    double gravity = 0.4; // energy loss after bounce
    double radius = 20;

    int width = 600, height = 400;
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

                vy+=gravity;

                // distance to mouse
                double dx = mouseX - ballX;
                double dy = mouseY - ballY;

                // spring pull
                vx += dx * spring;
                vy += dy * spring;


                // apply friction
                double friction = 0.96;
                vx *= friction;
                vy *= friction;


                // update position
                ballX += vx;
                ballY += vy;
                // WALL COLLISIONS

                // Left wall
                if (ballX - radius < 0) {
                    ballX = radius;
                    vx = -vx * damping;
                }
                // Right wall
                if (ballX + radius > width) {
                    ballX = width - radius;
                    vx = -vx * damping;
                }
                // Top wall
                if (ballY - radius < 0) {
                    ballY = radius;
                    vy = -vy * damping;
                }
                // Bottom wall
                if (ballY + radius > height) {
                    ballY = height - radius;
                    vy = -vy * damping;
                }
                // stop tiny jiggle at near zero
                if (Math.abs(vy) < 0.1||Math.abs(vx)<0.1) {
                    vy = 0;
                    vx=0;
                }


                // draw scene
                gc.setFill(Color.BLACK);
                gc.fillRect(0, 0, width, height);

                gc.setFill(Color.ORANGE);
                gc.fillOval(ballX - radius, ballY - radius, radius * 2, radius * 2);

            }
        }.start();

        stage.setScene(new Scene(new StackPane(canvas)));
        stage.setTitle("Mouse Follow + Wall Bounce");
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}