import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import java.util.HashSet;
import java.util.Set;
public class p4 extends Application{
    double playerX=0,playerY=0;
    double vx=0,vy=0;
    double ax=0,ay=0;
    //camera variable
    double camx=0,camy=0;
    double camvx=0,camvy=0;
    double k=30;
    double mass=1.3;
    double c=2*Math.sqrt(k*mass);
    double force=600;
    double friction=0.97;
    double lookAheadFactor=0.8;
    Set<KeyCode>Keys=new HashSet<>();
    long lastTime=System.nanoTime();
    @Override
    public void start(Stage stage) {
        int width = 800, height = 600;
        Canvas canvas = new Canvas(width, height);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        Scene scene = new Scene(new StackPane(canvas));
        stage.setScene(scene);
        stage.setTitle("Player Momentum + Look-Ahead Camera");
        stage.show();
//Track keys pressed
        scene.setOnKeyPressed(e ->Keys.add(e.getCode()));
        scene.setOnKeyReleased(e ->Keys.remove(e.getCode()));
        new AnimationTimer(){
       @Override
       public void handle(long now){
           double dt=(now-lastTime)/1e9;
           lastTime=now;if (dt>0.05)dt=0.05;
           //player input force

       double fx=0,fy=0;
       if (Keys.contains(KeyCode.W))fy-=force;
       if (Keys.contains(KeyCode.S))fy+=force;
       if (Keys.contains(KeyCode.A))fx-=force;
       if (Keys.contains(KeyCode.W))fx+=force;
       //player position
           ax=fx/mass;
           ay=fy/mass;
           vx+=ax*dt;
           vy+=ay*dt;
           // Apply friction (air resistance)
           vx *= friction;
           vy *= friction;

           playerX+=vx*dt;
           playerY+=ay*dt;
           //camera look ahead target
           double targetX=playerX+vx*lookAheadFactor;
           double targetY=playerY+vy*lookAheadFactor;
           double dx=camx-targetX;
           double dy=camy-targetY;
           double fxCam=-k*dx-c*camvx;
           double fycam=-k*dy-c*camvy;
           double axcam=fxCam/mass;
           double aycam=fycam/mass;
           camvx+=axcam*dt;
           camvy+=aycam*dt;
           camx+=camvx*dt;
           camy+=camvy*dt;
           // --- Drawing ---
           gc.setFill(Color.BLACK);
           gc.fillRect(0, 0, width, height);

           // Centered zoomed world view
           gc.save();
           gc.translate(width / 2, height / 2);
           gc.translate(-camx, -camy);

           // Grid for motion context
           gc.setStroke(Color.DARKGRAY);
           for (int i = -2000; i <= 2000; i += 100) {
               gc.strokeLine(i, -2000, i, 2000);
               gc.strokeLine(-2000, i, 2000, i);
           }
           // Player
           gc.setFill(Color.ORANGE);
           gc.fillOval(playerX - 15, playerY - 15, 30, 30);

           gc.restore();

           // Camera Center Marker
           gc.setFill(Color.CYAN);
           gc.fillOval(width / 2 - 5, height / 2 - 5, 10, 10);
       }
        }.start();
    }

    public static void main(String[] args) {
        launch();
    }
}


