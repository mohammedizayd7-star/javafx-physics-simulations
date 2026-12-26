import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.animation.AnimationTimer;

public class FollowMouseBall extends Application {

    double mouseX = 300;
    double mouseY = 200;
    double radius = 20;

    @Override
    public void start(Stage stage) {

        Canvas canvas = new Canvas(600, 400);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        // Track mouse movement
        canvas.setOnMouseMoved(e -> {
            mouseX = e.getX();
            mouseY = e.getY();
        });

        // Animation loop: runs ~60 times/second
        new AnimationTimer() {
            @Override
            public void handle(long now) {
                gc.setFill(Color.BLACK);
                gc.fillRect(0, 0, 600, 400); // clear screen

                gc.setFill(Color.RED);
                gc.fillOval(mouseX - radius, mouseY - radius, radius * 2, radius * 2);
            }
        }.start();

        stage.setScene(new Scene(new StackPane(canvas)));
        stage.setTitle("Ball Follows Mouse");
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}

