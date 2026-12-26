import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
public class gravity extends Application {
    double ballX=300;
    double ballY=50;
    double radius=20;

    double vy = 0;      // vertical velocity
    double gravity = 0.4;   // strength of gravity
    double bounce = 0.7;    // bounce energy retention (0-1)
    double floorFriction = 0.98; // friction when rolling on floor
    @Override
    public void start(Stage stage) {

        Canvas canvas = new Canvas(600, 400);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        new AnimationTimer() {
            @Override
            public void handle(long now) {

                // apply gravity
                vy += gravity;

                // update position
                ballY += vy;

                // floor collision
                double floor = 400 - radius; // floor height

                if (ballY > floor) {
                    ballY = floor;         // keep ball on floor
                    vy = -vy * bounce;     // reverse velocity + lose energy

                    // stop tiny jiggle at near zero
                    if (Math.abs(vy) < 0.1) {
                        vy = 0;
                    }
                }

                // friction only when on or near floor
                if (ballY >= floor - 1) {
                    vy *= floorFriction;
                }

                // draw
                gc.setFill(Color.BLACK);
                gc.fillRect(0, 0, 600, 400);

                gc.setFill(Color.CYAN);
                gc.fillOval(ballX - radius, ballY - radius, radius * 2, radius * 2);
            }
        }.start();

        stage.setScene(new Scene(new StackPane(canvas)));
        stage.setTitle("Gravity + Bounce Ball");
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}
