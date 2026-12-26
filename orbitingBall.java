import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

public class orbitingBall extends Application {
    // Orbit parameters
    double radius = 120;
    double radius2=240;
    double radiusnew=50;// pixels (orbit size)
    double angularSpeed = Math.PI/4 ;
    double moonAngularspeed=Math.PI;
    double moon2angularspeed=Math.PI;// radians per second (~90°/s)
    double theta = 0;
    double moontheta=0;// current angle (radians)
    double moon2theta=0;
    // Center (cursor)
    double worldcx = 400, worldcy = 300;
    double camX = 0, camY = 0;
    double zoom = 1.0, targetZoom = 1.0, zoomVel = 0;

    double mass = 1;

    double zoomK = 10;
    double zoomC = 2 * Math.sqrt(zoomK * mass);


    // Ball
    double ballX, ballY;
    double ball2X,ball2Y;
    double ball2radius=15;
    double ballRadius = 12;
    long lastTime = System.nanoTime();

double moonballX,moonballY;
double moonballRadius=8;
double moonball2x,moonball2Y;
double moonball2radius=8;

    @Override
    public void start(Stage stage) {
        int width = 800, height = 600;
        Canvas canvas = new Canvas(width, height);
        GraphicsContext gc = canvas.getGraphicsContext2D();
        canvas.setOnScroll(e -> {
            double mouseX = e.getX();
            double mouseY = e.getY();
            double zoomFactor = (e.getDeltaY() > 0) ? 1.1 : 1 / 1.1;

            // World coordinates of mouse before zoom
            double worldXBefore = camX + (mouseX - width / 2) / zoom;
            double worldYBefore = camY + (mouseY - height / 2) / zoom;


            // Apply new zoom
            targetZoom *= zoomFactor;
            targetZoom = Math.max(0.4, Math.min(3.0, targetZoom));

            // World coordinates after zoom (if camera didn’t move)
            double worldXAfter = camX + (mouseX - width / 2) / targetZoom;
            double worldYAfter = camY + (mouseY - height / 2) / targetZoom;

            // Adjust camera so mouse world point stays fixed
            camX += (worldXBefore - worldXAfter);
            camY += (worldYBefore - worldYAfter);
        });

        // Keep orbit center at the mouse position

        new AnimationTimer() {
            @Override
            public void handle(long now) {
                // delta time in seconds
                double dt = (now - lastTime) / 1e9;
                lastTime = now;

                // advance angle (wrap optional)
                theta += angularSpeed * dt;
                if (theta > Math.PI * 2) theta -= Math.PI * 2;/*here we use this logic to only do a circle
                i.e 2pi without this condition the circle might extend upto Infinit-pi*/
                 // parametric orbit: x = cx + r cosθ, y = cy + r sinθ
                ballX = worldcx + radius * Math.cos(theta);
                ballY = worldcy + radius * Math.sin(theta);
                ball2X=worldcx+radius2*Math.cos(theta);
                ball2Y=worldcy+radius2*Math.sin(theta);
                // Moon orbit
                moontheta += moonAngularspeed * dt;
                if (moontheta > Math.PI * 2) moontheta -= Math.PI * 2;

                moonballX = ballX + radiusnew * Math.cos(moontheta);
                moonballY = ballY + radiusnew * Math.sin(moontheta);
                moon2theta+=moon2angularspeed*dt;
                if (moon2theta>Math.PI*2)moon2theta-=Math.PI * 2;
                moonball2x=ball2X+radiusnew*Math.cos(moon2theta);
                moonball2Y=ball2Y+radiusnew*Math.sin(moon2theta);
                // Zoom spring
                double dz = zoom - targetZoom;
                double fz = -zoomK * dz - zoomC * zoomVel;
                zoomVel += fz / mass * dt;
                zoom += zoomVel * dt;
                gc.save();
                gc.translate(width / 2, height / 2);
                gc.scale(zoom, zoom);
               gc.translate(-camX, -camY);
               gc.translate(-width/2,-height/2);
                // draw
                gc.setFill(Color.BLACK);
                gc.fillRect(0, 0, width, height);
                gc.setFill(Color.YELLOW);
                gc.fillOval(worldcx - 4, worldcy - 4, 8, 8);
                // draw ball (centered)
                gc.setFill(Color.GREEN);
                gc.fillOval(ballX - ballRadius, ballY - ballRadius, ballRadius * 2, ballRadius * 2);
                //draw2nd ball
                gc.setFill(Color.DARKGREEN);
                gc.fillOval(ball2X-ball2radius,ball2Y-ball2radius,ball2radius*2,ball2radius*2);
                gc.setFill(Color.GRAY);
                gc.fillOval(moonballX-moonballRadius,moonballY-moonballRadius,moonballRadius*2,moonballRadius*2);
                gc.setFill(Color.WHITE);
                gc.fillOval(moonball2x-moonball2radius,moonball2Y-moonball2radius,moonball2radius*2,moonball2radius*2);
                gc.restore();
            }
        }.start();

        stage.setTitle("Perfect Orbit (Parametric Unit Circle)");
        stage.setScene(new Scene(new StackPane(canvas)));
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}

