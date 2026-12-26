import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

public class ElasticBallFollow extends Application {

    double mouseX = 300, mouseY = 200;
    double ballX = 300, ballY = 200;
    double vx = 0, vy = 0; // velocities

    double spring = 0.05;   // pull strength (elasticity)
    double damping = 0.85;  // bouncing energy loss
    double radius = 20;

    @Override
    public void start(Stage stage) {

        Canvas canvas = new Canvas(600, 400);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        // track mouse
        canvas.setOnMouseMoved(e -> {
            mouseX = e.getX();
            mouseY = e.getY();
        });

        new AnimationTimer() {
            @Override
            public void handle(long now) {

                // distance to mouse
                double dx = mouseX - ballX;
                double dy = mouseY - ballY;

                // spring force (Hooke's Law)
                vx += dx * spring;
                vy += dy * spring;

                // apply damping (friction/energy loss)
                vx *= damping;
                vy *= damping;

                // update ball
                ballX += vx;
                ballY += vy;

                // draw
                gc.setFill(Color.BLACK);
                gc.fillRect(0, 0, 600, 400);

                gc.setFill(Color.ORANGE);
                gc.fillOval(ballX - radius, ballY - radius, radius * 2, radius * 2);
            }
        }.start();

        stage.setScene(new Scene(new StackPane(canvas)));
        stage.setTitle("Elastic Bouncy Mouse Follow Ball");
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}
