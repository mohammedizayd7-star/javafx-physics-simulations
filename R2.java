import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import java.util.ArrayList;

public class R2 extends Application {
static class Vec2{
    double x,y;
    Vec2(double x,double y){
        this.x=x;
        this.y=y;
    }
    Vec2(Vec2 v){
        this.x=v.x;
        this.y=v.y;
    }
    Vec2 add(Vec2 v){
        return new Vec2(x+v.x,y+v.y);
    }
    Vec2 sub(Vec2 v){
        return new Vec2(x-v.x,y-v.y);
    }
    Vec2 scale(double s){
        return new Vec2(x*s,y*s);
    }
    void addInplace(Vec2 v){
        x+=v.x;y+=v.y;
    }
    void subInplace(Vec2 v){
        x-=v.x;y-=v.y;
    }
    double length(){return Math.sqrt(x*x+y*y);}
    void set(double nx,double ny){x=nx;y=ny;
}
}
static class VerletParticle{
        Vec2 position;
        Vec2 prevposition;
        Vec2 accelaration;
        VerletParticle(double x,double y){
            position=new Vec2(x,y);
            prevposition=new Vec2(x,y);
            accelaration=new Vec2(0,0);
        }
        void addForce(Vec2 f){
            accelaration.addInplace(f);
        }
        void update(double dt){
            Vec2 temp=new Vec2(position);
            Vec2 displacement=position.sub(prevposition).scale(0.98);        //Damping factor
            position.addInplace(accelaration.scale(dt*dt));
            prevposition=temp;
            accelaration.set(0,0);
        }
        }
        static class DistanceConstraint{
        VerletParticle p1,p2;
        double restlength;
        DistanceConstraint(VerletParticle p1,VerletParticle p2,double restlength){
            this.p1=p1;
            this.p2=p2;
            this.restlength=restlength;
        }
        void satisfy(){
            Vec2 delta=p2.position.sub(p1.position);
            double dist=delta.length();
            if (dist<1e-6)return;
            double diff=(dist-restlength)/dist;
            Vec2 correction=delta.scale(0.5*diff);
            p1.position.addInplace(correction);
            p2.position.subInplace(correction);
        }
        }
        ArrayList<VerletParticle> particles=new ArrayList<>();
        ArrayList<DistanceConstraint> constraints=new ArrayList<>();
        int grabbedIndex=-1;
        int hoveredIndex=-1;
        boolean isDragging=false;
  Vec2 mousePos=new Vec2(0,0);
    @Override
    public void start(Stage stage) {

        Canvas canvas = new Canvas(900, 900);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        createRope();
        canvas.setOnMouseMoved(e-> {
            mousePos.set(e.getX(),e.getY());
            hoveredIndex=-1;
            for (int i=0;i<particles.size();i++){
                if (distance(e.getX(),e.getY(),particles.get(i).position.x,particles.get(i).position.y)<14){
                    hoveredIndex=i;
                    break;
                }
            }
        });
        canvas.setOnMousePressed(e -> {
            mousePos.set(e.getX(), e.getY());
            grabbedIndex = -1;

            // avoid grabbing anchor points (0 and last)
            for (int i = 1; i < particles.size() - 1; i++) {
                if (distance(e.getX(), e.getY(),
                        particles.get(i).position.x,
                        particles.get(i).position.y) < 14) {
                    grabbedIndex = i;
                    isDragging = true;
                    break;
                }
            }
        });

        canvas.setOnMouseDragged(e->{
    mousePos.set(e.getX(),e.getY());
    });
        canvas.setOnMouseReleased(e -> {
            grabbedIndex = -1;
            isDragging = false;
        });

        AnimationTimer timer = new AnimationTimer() {
            long prev = 0;

            @Override
            public void handle(long now) {
                if (prev == 0) {
                    prev = now;
                    return;
                }

                double dt = (now - prev) * 1e-9;
                prev = now;

                simulate(dt, gc);
            }
        };

        timer.start();

        stage.setScene(new Scene(new StackPane(canvas)));
        stage.setTitle("Advanced Verlet Rope Simulation");
        stage.show();
    }
    void createRope() {
        int count = 20;
        double startX = 450;
        double startY = 150;
        double spacing = 25;

        for (int i = 0; i < count; i++) {
            particles.add(new VerletParticle(startX, startY + i * spacing));

            if (i > 0) {
                constraints.add(new DistanceConstraint(
                        particles.get(i - 1),
                        particles.get(i),
                        spacing
                ));
            }
        }
        // Second anchor (last particle)
        particles.get(particles.size()-1).position.set(650,150);
        particles.get(particles.size()-1).prevposition.set(650,150);

    }

    void simulate(double dt, GraphicsContext gc) {

        // 1 — Gravity (still exclude anchors)
        for (int i = 1; i < particles.size() - 1; i++) {
            particles.get(i).addForce(new Vec2(0, 900));
        }

        // 2 — Verlet integrate
        for (VerletParticle p : particles) {
            p.update(dt);
        }

        // 3 — Smooth dragging (apply before constraints, so constraints can propagate)
        if (isDragging && grabbedIndex != -1) {
            VerletParticle p = particles.get(grabbedIndex);

            Vec2 toMouse = new Vec2(mousePos.x - p.position.x, mousePos.y - p.position.y);
            // stronger spring factor (try 0.45 - 0.6 if you want snappier)
            p.position.addInplace(toMouse.scale(0.45));

            // Optionally also nudge prevPosition to reduce wobble:
            // p.prevPosition.addInPlace(toMouse.scale(0.35));
        }

        // 4 — Constraint solving (stiffen rope)
        for (int i = 0; i <8 ; i++) {
            for (DistanceConstraint c : constraints) {
                c.satisfy();
            }
        }

        // 5 — Now *fix anchors* AFTER constraints so they cannot be moved
        particles.get(0).position.set(450,150);
        particles.get(0).prevposition.set(450,150);

        VerletParticle end = particles.get(particles.size()-1);
        end.position.set(650,600);
        end.prevposition.set(650,600);

        draw(gc);
    }

    void draw(GraphicsContext gc) {
        gc.clearRect(0, 0, 900, 900);

        gc.setStroke(Color.GRAY);
        gc.setLineWidth(3);

        for (DistanceConstraint c : constraints) {
            gc.strokeLine(
                    c.p1.position.x, c.p1.position.y,
                    c.p2.position.x, c.p2.position.y
            );
        }
        /*for (DistanceConstraint c : constraints) {

            // start & end points
            double x1 = c.p1.position.x;
            double y1 = c.p1.position.y;
            double x2 = c.p2.position.x;
            double y2 = c.p2.position.y;

            // midpoint of the link
            double mx = (x1 + x2) * 0.5;
            double my = (y1 + y2) * 0.5;

            // angle of the segment
            double angle = Math.atan2(y2 - y1, x2 - x1);

            // link size
            double linkLength = 20;   // along direction
            double linkWidth  = 8;    // thickness of chain link

            gc.save();                      // save transform state
            gc.translate(mx, my);           // move to midpoint
            gc.rotate(Math.toDegrees(angle)); // rotate canvas

            gc.setStroke(Color.DARKGRAY);
            gc.setLineWidth(4);

            // draw the link as an oval/capsule
            gc.strokeOval(-linkLength/2, -linkWidth/2, linkLength, linkWidth);

            gc.restore();                   // restore unrotated state
        }*/
        // chain links drawing
        for (int i = 0; i < constraints.size(); i++) {
            DistanceConstraint c = constraints.get(i);

            double x1 = c.p1.position.x;
            double y1 = c.p1.position.y;
            double x2 = c.p2.position.x;
            double y2 = c.p2.position.y;

            double dx = x2 - x1;
            double dy = y2 - y1;
            double dist = Math.hypot(dx, dy);
            if (dist < 1e-3) continue; // skip degenerate

            double mx = (x1 + x2) * 0.5;
            double my = (y1 + y2) * 0.5;

            double angle = Math.atan2(dy, dx);

            // alternate orientation for realism
            if ((i % 2) == 1) angle += Math.PI / 2;

            // make link length based on actual spacing
            double linkLength = c.restlength * 0.96; // slight overlap
            double linkWidth  = Math.max(6, c.restlength * 0.22); // thickness relative to spacing

            gc.save();
            gc.translate(mx, my);
            gc.rotate(Math.toDegrees(angle));


            // metal style: fill + stroke
            gc.setFill(Color.web("#d9d9d9"));
            gc.fillOval(-linkLength/2, -linkWidth/2, linkLength, linkWidth);

            gc.setStroke(Color.web("#6f6f6f"));
            gc.setLineWidth(2);
            gc.strokeOval(-linkLength/2, -linkWidth/2, linkLength, linkWidth);

            gc.restore();
        }


        if (hoveredIndex != -1) {
            gc.setFill(Color.GREEN);
            VerletParticle hp = particles.get(hoveredIndex);
            gc.fillOval(hp.position.x - 6, hp.position.y - 6, 12, 12);
        }

        // Grabbed highlight
        if (grabbedIndex != -1) {
            gc.setFill(Color.ORANGE);
            VerletParticle gp = particles.get(grabbedIndex);
            gc.fillOval(gp.position.x - 8, gp.position.y - 8, 16, 16);
        }

        // Anchors (blue)
        gc.setFill(Color.BLUE);
        gc.fillOval(particles.get(0).position.x - 6, particles.get(0).position.y - 6, 12, 12);

        gc.fillOval(
                particles.get(particles.size()-1).position.x - 6,
                particles.get(particles.size()-1).position.y - 6,
                12, 12
        );
    }

    double distance(double x1, double y1, double x2, double y2) {
        return Math.sqrt((x2 - x1)*(x2 - x1) + (y2 - y1)*(y2 - y1));
    }

    public static void main(String[] args) {
        launch(args);
    }
}


