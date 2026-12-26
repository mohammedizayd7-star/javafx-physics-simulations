import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

public class Spring1D extends Application {

    double x = 300;      // ball position
    double v = 0;        // velocity

    double k = 5;        // spring stiffness
    double c = 0.2;      // damping (energy loss)
    double mass = 1;     // mass of ball

    double targetX = 300; // rest (equilibrium) position

    long lastTime = System.nanoTime();

    @Override
    public void start(Stage stage) {

        Canvas canvas = new Canvas(800, 400);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        // mouse moves equilibrium point
        canvas.setOnMouseMoved(e -> targetX = e.getX());

        new AnimationTimer() {
            @Override
            public void handle(long now) {

                double dt = (now - lastTime) / 1e9;
                lastTime = now;

                if (dt > 0.05) dt = 0.05; // safety (avoid big jumps)

                // spring distance from target
                double stretch = x - targetX;

                // forces
                double springForce = -k * stretch;
                double dampingForce = -c * v;
                double force = springForce + dampingForce;

                // acceleration
                double a = force / mass;

                // update motion
                v += a * dt;
                x += v * dt;

                // draw scene
                gc.setFill(Color.BLACK);
                gc.fillRect(0, 0, 800, 400);

                // draw target (anchor)
                gc.setFill(Color.YELLOW);
                gc.fillOval(targetX - 5, 200 - 5, 10, 10);

                // draw spring line
                gc.setStroke(Color.GRAY);
                gc.setLineWidth(2);
                gc.strokeLine(targetX, 200, x, 200);

                // draw ball
                gc.setFill(Color.CYAN);
                gc.fillOval(x - 12, 200 - 12, 24, 24);
            }
        }.start();

        stage.setScene(new Scene(new StackPane(canvas)));
        stage.setTitle("Soft Spring with Damping (1D)");
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}

