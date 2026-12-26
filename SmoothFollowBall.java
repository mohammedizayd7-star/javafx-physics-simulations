import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.animation.AnimationTimer;

public class SmoothFollowBall extends Application {

    double mouseX = 300;
    double mouseY = 200;

    double ballX = 300;
    double ballY = 200;
    double radius = 20;

    double followSpeed = 0.1; // 0.1 = 10% per frame

    @Override
    public void start(Stage stage) {

        Canvas canvas = new Canvas(600, 400);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        canvas.setOnMouseMoved(e -> {
            mouseX = e.getX();
            mouseY = e.getY();
        });

        new AnimationTimer() {
            @Override
            public void handle(long now) {

                // Smooth follow calculation
                ballX += (mouseX - ballX) * followSpeed;
                ballY += (mouseY - ballY) * followSpeed;

                // Draw
                gc.setFill(Color.BLACK);
                gc.fillRect(0, 0, 600, 400);

                gc.setFill(Color.RED);
                gc.fillOval(ballX - radius, ballY - radius, radius * 2, radius * 2);
            }
        }.start();

        stage.setScene(new Scene(new StackPane(canvas)));
        stage.setTitle("Smooth Follow Ball");
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}
