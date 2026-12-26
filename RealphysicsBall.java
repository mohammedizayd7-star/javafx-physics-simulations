import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

public class RealphysicsBall extends Application {

    double mouseX = 300;
    double mouseY = 200;

    double ballX = 300;
    double ballY = 200;

    double vx = 0; // velocity X
    double vy = 0; // velocity Y

    double accel = 0.5; // how strongly mouse pulls the ball
    double drag = 0.92; // friction / air resistance
    double radius = 50;

    @Override
    public void start(Stage stage) {

        Canvas canvas = new Canvas(600, 400);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        // update mouse position
        canvas.setOnMouseMoved(e -> {
            mouseX = e.getX();
            mouseY = e.getY();
        });

        new AnimationTimer() {
            @Override
            public void handle(long now) {

                // calculate distance to mouse
                double dx = mouseX - ballX;
                double dy = mouseY - ballY;

                // acceleration toward mouse
                vx += (dx * accel)  ;
                vy += (dy * accel) ;

                // apply drag (friction)
                vx *= drag;
                vy *= drag;

                // update ball position
                ballX += vx;
                ballY += vy;

                // draw everything
                gc.setFill(Color.CADETBLUE);
                gc.fillRect(0, 0, 600, 400);

                gc.setFill(Color.DARKGREEN);
                gc.fillOval(ballX - radius, ballY - radius, radius * 2, radius * 2);
            }
        }.start();

        stage.setScene(new Scene(new StackPane(canvas)));
        stage.setTitle("Real Physics Ball Follows Mouse");
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}
