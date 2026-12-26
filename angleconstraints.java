import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import java.util.ArrayList;

public class angleconstraints extends Application {

    // --------------------- VEC2 ----------------------
    static class Vec2 {
        double x, y;
        Vec2(double x, double y) { this.x = x; this.y = y; }
        Vec2(Vec2 v) { this.x = v.x; this.y = v.y; }

        Vec2 add(Vec2 v) { return new Vec2(x + v.x, y + v.y); }
        Vec2 sub(Vec2 v) { return new Vec2(x - v.x, y - v.y); }
        Vec2 scale(double s) { return new Vec2(x * s, y * s); }

        void addInplace(Vec2 v) { x += v.x; y += v.y; }
        void subInplace(Vec2 v) { x -= v.x; y -= v.y; }

        double length() { return Math.sqrt(x * x + y * y); }

        void set(double nx, double ny) { x = nx; y = ny; }
    }

    // ---------------- VERLET PARTICLE ----------------
    static class VerletParticle {
        Vec2 position;
        Vec2 prevposition;
        Vec2 accelaration;

        double mass = 1.0;    // DEFAULT MASS

        VerletParticle(double x, double y) {
            position = new Vec2(x, y);
            prevposition = new Vec2(x, y);
            accelaration = new Vec2(0, 0);
        }

        void addForce(Vec2 f) {
            accelaration.addInplace(new Vec2(f.x / mass, f.y / mass));
        }

        void update(double dt) {
            Vec2 temp = new Vec2(position);
            Vec2 displacement = position.sub(prevposition).scale(0.999);

            position.addInplace(displacement);
            position.addInplace(accelaration.scale(dt * dt));

            prevposition = temp;
            accelaration.set(0, 0);
        }

        Vec2 getVelocity() {
            return position.sub(prevposition);
        }

        void setVelocity(Vec2 v) {
            prevposition = position.sub(v);
        }

    }

    // --------------- DISTANCE CONSTRAINT --------------

    static class Constraints {
        VerletParticle p1, p2;
        double restlength;

        double lambda = 0;
        double compliance = 1e-9;

        Constraints(VerletParticle p1, VerletParticle p2, double restlength) {
            this.p1 = p1;
            this.p2 = p2;
            this.restlength = restlength;
        }

        void satisfy(double dt) {
            Vec2 delta = p2.position.sub(p1.position);
            double dist = delta.length();
            if (dist < 1e-6) return;

            double C = dist - restlength;
            Vec2 grad1 = delta.scale(-1.0 / dist);
            Vec2 grad2 = delta.scale( 1.0 / dist);

            double w1 = 1.0 / p1.mass;
            double w2 = 1.0 / p2.mass;

            double alphaTilde = compliance / (dt * dt);
            double denom = w1 + w2 + alphaTilde;

            double dlambda = -(C + alphaTilde * lambda) / denom;
            lambda += dlambda;

            p1.position.addInplace(grad1.scale(w1 * dlambda));
            p2.position.addInplace(grad2.scale(w2 * dlambda));
        }
    }
    static class AngleBendConstraint {
        VerletParticle pA, pB, pC;
        double restAngle;
        double compliance =1e-3;//tune this for stiffness
        double lambda = 0;          // XPBD Lagrange multiplier

        AngleBendConstraint(VerletParticle a, VerletParticle b, VerletParticle c, double restAngle) {
            this.pA = a;
            this.pB = b;
            this.pC = c;
            this.restAngle = restAngle;
        }

        void satisfy(double dt) {
            // vectors from center particle B
            Vec2 a = pA.position.sub(pB.position);
            Vec2 c = pC.position.sub(pB.position);

            double la = a.length();
            double lc = c.length();
            if (la < 1e-8 || lc < 1e-8) return;

            // normalized
            Vec2 na = a.scale(1.0 / la);
            Vec2 nc = c.scale(1.0 / lc);

            // compute signed angle using atan2(cross, dot)
            double dot = Math.max(-1.0, Math.min(1.0, na.x * nc.x + na.y * nc.y));
            double cross = na.x * nc.y - na.y * nc.x;
            double angle = Math.atan2(cross, dot);

            // constraint C = angle - restAngle
            // normalize angle difference to [-PI, PI]
            double C = angle - restAngle;
            while (C > Math.PI)  C -= 2.0 * Math.PI;
            while (C < -Math.PI) C += 2.0 * Math.PI;

            // === GRADIENTS (correct magnitude-aware XPBD gradients) ===

            // perp(a) = rotate 90 degrees
            Vec2 gradA = new Vec2(-a.y, a.x).scale(1.0 / (la * la));

            // sign flipped to match atan2 derivative direction
            Vec2 gradC = new Vec2(-c.y, c.x).scale(-1.0 / (lc * lc));

            // gradB so gradients sum to zero (rigid translate consistency)
            Vec2 gradB = new Vec2(
                    -gradA.x - gradC.x,
                    -gradA.y - gradC.y
            );

            // Inverse masses
            double wA = 1.0 / pA.mass;
            double wB = 1.0 / pB.mass;
            double wC = 1.0 / pC.mass;

            // XPBD compliance term
            double alphaTilde = compliance / (dt * dt);

            // denominator = Σ(w_i * |grad_i|²) + alphaTilde
            double denom =
                    wA * (gradA.x * gradA.x + gradA.y * gradA.y) +
                            wB * (gradB.x * gradB.x + gradB.y * gradB.y) +
                            wC * (gradC.x * gradC.x + gradC.y * gradC.y) +
                            alphaTilde;

            if (denom < 1e-12) return;

            // XPBD Lagrange multiplier update
            double rawD = -(C + alphaTilde * lambda) / denom;

// clamp dlambda to avoid explosive single-step impulses
            double maxDL = 0.15; // try 0.15 — reduce to 0.05 if still twitchy
            if (rawD > maxDL) rawD = maxDL;
            if (rawD < -maxDL) rawD = -maxDL;

            double dlambda = rawD;
            lambda += dlambda;


            // Apply corrections
            pA.position.addInplace(gradA.scale(wA * dlambda));
            pB.position.addInplace(gradB.scale(wB * dlambda));
            pC.position.addInplace(gradC.scale(wC * dlambda));
        }
    }

    // --------------- BENDING (DISTANCE-BASED) CONSTRAINT --------------



    // ======================================================
// SEGMENT - SEGMENT CLOSEST POINT DISTANCE (minimal)
// ======================================================
    static class SegmentCollisionConstraint {

        VerletParticle a, b, c, d;
        double s, t;              // barycentric coords
        double restDist;
        double lambda = 0;
        double compliance = 1e-6;

        SegmentCollisionConstraint(
                VerletParticle a, VerletParticle b,
                VerletParticle c, VerletParticle d,
                double s, double t,
                double restDist
        ) {
            this.a = a;
            this.b = b;
            this.c = c;
            this.d = d;
            this.s = s;
            this.t = t;
            this.restDist = restDist;
        }

        void satisfy(double dt) {
            // P = (1-s)A + sB
            Vec2 P = a.position.scale(1 - s).add(b.position.scale(s));
            Vec2 Q = c.position.scale(1 - t).add(d.position.scale(t));

            Vec2 diff = P.sub(Q);
            double dist = diff.length();
            if (dist < 1e-8) return;

            double C = dist - restDist;
            if (C >= 0) return; // no penetration

            Vec2 n = diff.scale(1.0 / dist); // collision normal

            // --- gradients (THIS is the key) ---
            Vec2 gradA = n.scale(  (1 - s));
            Vec2 gradB = n.scale(        s);
            Vec2 gradC = n.scale( -(1 - t));
            Vec2 gradD = n.scale(       -t);

            double wA = 1.0 / a.mass;
            double wB = 1.0 / b.mass;
            double wC = 1.0 / c.mass;
            double wD = 1.0 / d.mass;

            double alphaTilde = compliance / (dt * dt);

            double denom =
                    wA * gradA.length() * gradA.length() +
                            wB * gradB.length() * gradB.length() +
                            wC * gradC.length() * gradC.length() +
                            wD * gradD.length() * gradD.length() +
                            alphaTilde;

            if (denom < 1e-12) return;

            double dlambda = -(C + alphaTilde * lambda) / denom;

            // clamp to avoid violent impulses
            double maxDL = 0.1;
            dlambda = Math.max(-maxDL, Math.min(maxDL, dlambda));

            lambda += dlambda;

            // apply corrections
            a.position.addInplace(gradA.scale(wA * dlambda));
            b.position.addInplace(gradB.scale(wB * dlambda));
            c.position.addInplace(gradC.scale(wC * dlambda));
            d.position.addInplace(gradD.scale(wD * dlambda));
        }
    }
    static class SegmentContact {
        double s, t;
        double dist;
    }


    // ------------------ VARS ---------------------------
    ArrayList<VerletParticle> particles = new ArrayList<>();
    ArrayList<Constraints> constraints = new ArrayList<>();
    ArrayList<AngleBendConstraint> angleConstraints = new ArrayList<>();
    ArrayList<SegmentCollisionConstraint> selfConstraints = new ArrayList<>();



    // debug collections
    ArrayList<double[]> debugNormals = new ArrayList<>();
    ArrayList<double[]> debugReflected = new ArrayList<>();
    ArrayList<double[]> debugTangents = new ArrayList<>(); // tangent / sliding vectors

    int hoveredIndex = -1;
    boolean isDragging = false;
    Vec2 mousePos = new Vec2(0, 0);

    final double anchorposX = 450;
    final double anchorposY = 150;

    // Obstacles
    double obstacleX = 500;
    double obstacleY = 500;
    double obstacleRadius = 80;

    double obstacle2X = 300;
    double obstacle2Y = 400;
    double obstacle2Radius = 60;

    double bounce1 = 0.8;  // Bouncier obstacle
    double bounce2 = 0.4;  // Less bouncy obstacle

    double particleRadius = 6.0;

    // -------------------- START -------------------------
    @Override
    public void start(Stage stage) {
        Canvas canvas = new Canvas(900, 900);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        createRope();

        canvas.setOnMouseMoved(e -> {
            mousePos.set(e.getX(), e.getY());
            hoveredIndex = -1;
            for (int i = 0; i < particles.size(); i++) {
                if (distance(e.getX(), e.getY(),
                        particles.get(i).position.x, particles.get(i).position.y) < 14) {
                    hoveredIndex = i;
                    break;
                }
            }
        });

        canvas.setOnMousePressed(e -> {
            mousePos.set(e.getX(), e.getY());
            isDragging = true;
        });

        canvas.setOnMouseDragged(e -> mousePos.set(e.getX(), e.getY()));

        canvas.setOnMouseReleased(e -> isDragging = false);

        AnimationTimer timer = new AnimationTimer() {
            long prev = 0;

            @Override
            public void handle(long now) {
                if (prev == 0) { prev = now; return; }

                double dt = (now - prev) * 1e-9;
                prev = now;

                int steps = 5; // try 4 or 5
                double subdt = dt / steps;

                for (int i = 0; i < steps; i++) {
                    simulate(subdt);
                }

                draw(gc);
            }
        };

        timer.start();

        stage.setScene(new Scene(new StackPane(canvas)));
        stage.setTitle("Rope + Heavy Weight Whip");
        stage.show();
    }

    // ------------------ CREATE ROPE -----------------------
    void createRope() {
        int count =40;
        double startX = anchorposX;
        double startY = anchorposY;
        int spacing = 12;

        for (int i = 0; i < count; i++) {
            VerletParticle p = new VerletParticle(startX, startY + i * spacing);

            if (i == count - 1) {
                p.mass = 5;     // HEAVY WEIGHT (realistic)
            }

            particles.add(p);

            if (i > 0) {
                constraints.add(new Constraints(particles.get(i - 1),
                        particles.get(i), spacing));
            }
        }
        for (int i = 0; i < particles.size() - 2; i++) {
            VerletParticle a = particles.get(i);
            VerletParticle b = particles.get(i + 1);
            VerletParticle c = particles.get(i + 2);

            // Compute rest angle (initial angle)
            Vec2 e1 = a.position.sub(b.position);
            Vec2 e2 = c.position.sub(b.position);

            double rest = Math.atan2(
                    e1.x * e2.y - e1.y * e2.x,
                    e1.x * e2.x + e1.y * e2.y
            );

            angleConstraints.add(new AngleBendConstraint(a, b, c, rest));
        }

        // pin the anchor
        particles.get(0).position.set(anchorposX, anchorposY);
        particles.get(0).prevposition.set(anchorposX, anchorposY);

    }
    void buildSelfCollisionConstraints(double dt) {

        selfConstraints.clear();

        double thickness = particleRadius * 2.2;
        double compliance = 1e-6;

        Vec2 closestA = new Vec2(0, 0);
        Vec2 closestB = new Vec2(0, 0);

        for (int i = 0; i < particles.size() - 1; i++) {

            VerletParticle A = particles.get(i);
            VerletParticle B = particles.get(i + 1);

            for (int j = i + 2; j < particles.size() - 1; j++) {

                if (Math.abs(i - j) <= 1) continue;

                VerletParticle C = particles.get(j);
                VerletParticle D = particles.get(j + 1);

                SegmentContact sc = new SegmentContact();

                double dist = segmentSegmentDistance(
                        A.position, B.position,
                        C.position, D.position,
                        closestA, closestB,
                        sc
                );

                if (dist < thickness) {
                    SegmentCollisionConstraint c =
                            new SegmentCollisionConstraint(
                                    A, B, C, D,
                                    sc.s, sc.t,
                                    thickness
                            );

                    c.compliance = compliance;
                    selfConstraints.add(c);
                }
            }
        }

        // reset lambdas
        for (SegmentCollisionConstraint c : selfConstraints)
            c.lambda = 0;
    }


    // -------------------- SIMULATE ------------------------

    void simulate(double dt) {

        // clear debug etc
        debugNormals.clear();
        debugReflected.clear();
        debugTangents.clear();


        // apply gravity
        for (int i = 1; i < particles.size(); i++) {
            VerletParticle p = particles.get(i);
            p.addForce(new Vec2(0, 600 * p.mass));
        }

        // Integrate motion
        for (VerletParticle p : particles) p.update(dt);

        // mouse drag for anchor
        if (isDragging) {
            VerletParticle anchor = particles.get(0);
            anchor.position.set(mousePos.x, mousePos.y);
            anchor.prevposition.set(mousePos.x, mousePos.y);
        }

        // --- XPBD solver ---

        // Reset λ for this frame
        for (Constraints c : constraints) c.lambda = 0;
        for (AngleBendConstraint ac : angleConstraints) ac.lambda = 0;
        buildSelfCollisionConstraints(dt);



        int iters = 18;// 15–25 recommended for stiff angle constraints

        for (int iter = 0; iter < iters; iter++) {

            // 1) Distance constraints FIRST (tension backbone)
            for (Constraints c : constraints) c.satisfy(dt);

            // 2) Angle constraints SECOND (torque)
            for (AngleBendConstraint ac : angleConstraints) ac.satisfy(dt);
            for (SegmentCollisionConstraint sc : selfConstraints)
                sc.satisfy(dt);
        }

        // friction/damping
        for (VerletParticle p : particles) {
            Vec2 v = p.getVelocity();
            v.x *= 0.99;
            v.y *= 0.99;
            p.setVelocity(v);
        }

        // heavy weight damping
        VerletParticle heavy = particles.get(particles.size() - 1);
        Vec2 hv = heavy.getVelocity();
        hv.x *= 0.992;
        hv.y *= 0.992;
        heavy.setVelocity(hv);

        // collision handling
        solveObjectCollisions();

        //solveSelfCollision();

        // re-pin anchor if not dragging
        if (!isDragging) {
            particles.get(0).position.set(anchorposX, anchorposY);
            particles.get(0).prevposition.set(anchorposX, anchorposY);
        }
    }

    // ---------------- COLLISIONS --------------------------
    void solveCircleCollision(VerletParticle p,
                              double ox, double oy,
                              double oradius,
                              double bouncefactor) {
        double dx = p.position.x - ox;
        double dy = p.position.y - oy;
        double dist = Math.sqrt(dx * dx + dy * dy);
        if (dist < 1e-6) return;

        double minDist = oradius + particleRadius;

        if (dist < minDist) {

            // --- 1. Push particle outside obstacle (resolve penetration) ---
            double overlap = minDist - dist;
            double nx = dx / dist;
            double ny = dy / dist;

            p.position.x += nx * overlap;
            p.position.y += ny * overlap;

            // --- 2. Velocity reflection for bounce ---
            Vec2 vel = p.getVelocity();

            // Dot product (how hard ball hits surface)
            double dot = vel.x * nx + vel.y * ny;

            if (dot < 0) {  // Only if moving INTO obstacle

                // --- Decompose into normal (hit) and sliding (tangent) parts ---
                double hitCompX = dot * nx;
                double hitCompY = dot * ny;

                double slideX = vel.x - hitCompX;
                double slideY = vel.y - hitCompY;

                // 1) Reflect normal component and apply bounce
                Vec2 reflected = new Vec2(
                        vel.x - 2 * dot * nx,
                        vel.y - 2 * dot * ny
                ).scale(bouncefactor);

                // 2) Combine reflected + slide (no extra friction yet)
                Vec2 finalVel = new Vec2(
                        reflected.x + slideX,
                        reflected.y + slideY
                );

                // 3) Light damping for stability
                finalVel.x *= 0.985;
                finalVel.y *= 0.985;

                // 4) Inject this velocity into Verlet
                p.setVelocity(finalVel);

                // === DEBUG: store reflected (BLUE) ===
                double reflectedDrawScale = 5.0;
                debugReflected.add(new double[]{
                        p.position.x,
                        p.position.y,
                        p.position.x + reflected.x * reflectedDrawScale,
                        p.position.y + reflected.y * reflectedDrawScale
                });

                // === DEBUG: store sliding (ORANGE) ===
                double slideDrawScale = 6.0;
                debugTangents.add(new double[]{
                        p.position.x,
                        p.position.y,
                        p.position.x + slideX * slideDrawScale,
                        p.position.y + slideY * slideDrawScale
                });

            } else {
                // Not hitting inward (grazing or moving away) — only show slide direction
                double hitCompX = dot * nx;
                double hitCompY = dot * ny;
                double slideX = vel.x - hitCompX;
                double slideY = vel.y - hitCompY;

                double slideDrawScale = 6.0;
                debugTangents.add(new double[]{
                        p.position.x,
                        p.position.y,
                        p.position.x + slideX * slideDrawScale,
                        p.position.y + slideY * slideDrawScale
                });
            }

            // === DEBUG: store normal vector (GREEN) ===
            double normalDrawScale = 30;
            double nxDraw = p.position.x + nx * normalDrawScale;
            double nyDraw = p.position.y + ny * normalDrawScale;

            debugNormals.add(new double[]{
                    p.position.x, p.position.y,
                    nxDraw, nyDraw
            });
        }
    }
    void solveObjectCollisions() {
        for (int i = 1; i < particles.size(); i++) {
            VerletParticle p = particles.get(i);
            solveCircleCollision(p, obstacleX, obstacleY, obstacleRadius, bounce1);
            solveCircleCollision(p, obstacle2X, obstacle2Y, obstacle2Radius, bounce2);
        }
    }
    // ======================================================
// BASIC ROPE SELF COLLISION (no barycentric, simple push)
// ======================================================
    double segmentSegmentDistance(
            Vec2 p1, Vec2 p2,
            Vec2 p3, Vec2 p4,
            Vec2 closestA, Vec2 closestB,
            SegmentContact out
    ) {
        Vec2 d1 = p2.sub(p1); // segment AB
        Vec2 d2 = p4.sub(p3); // segment CD
        Vec2 r  = p1.sub(p3);

        double a = d1.x*d1.x + d1.y*d1.y;
        double e = d2.x*d2.x + d2.y*d2.y;
        double f = d2.x*r.x  + d2.y*r.y;

        double s, t;

        if (a <= 1e-9 && e <= 1e-9) {
            s = t = 0.0;
        }
        else if (a <= 1e-9) {
            s = 0.0;
            t = f / e;
            t = Math.max(0, Math.min(1, t));
        }
        else {
            double c = d1.x*r.x + d1.y*r.y;
            if (e <= 1e-9) {
                t = 0.0;
                s = Math.max(0, Math.min(1, -c / a));
            }
            else {
                double b = d1.x*d2.x + d1.y*d2.y;
                double denom = a*e - b*b;

                if (Math.abs(denom) > 1e-9) {
                    s = (b*f - c*e) / denom;
                    s = Math.max(0, Math.min(1, s));
                } else {
                    s = 0.0;
                }

                t = (b*s + f) / e;
                t = Math.max(0, Math.min(1, t));
            }
        }

        // Closest points
        closestA.set(
                p1.x + d1.x * s,
                p1.y + d1.y * s
        );
        closestB.set(
                p3.x + d2.x * t,
                p3.y + d2.y * t
        );

        // OUTPUT barycentric coords
        out.s = s;
        out.t = t;

        double dx = closestA.x - closestB.x;
        double dy = closestA.y - closestB.y;

        out.dist = Math.sqrt(dx*dx + dy*dy);
        return out.dist;
    }




    // --------------------- DRAW --------------------------
    void draw(GraphicsContext gc) {
        gc.clearRect(0, 0, 900, 900);

        // obstacles
        gc.setFill(Color.DARKRED);
        gc.fillOval(obstacleX - obstacleRadius, obstacleY - obstacleRadius,
                obstacleRadius * 2, obstacleRadius * 2);

        gc.setFill(Color.PURPLE);
        gc.fillOval(obstacle2X - obstacle2Radius, obstacle2Y - obstacle2Radius,
                obstacle2Radius * 2, obstacle2Radius * 2);

        // rope (constraints)
        gc.setStroke(Color.GRAY);
        gc.setLineWidth(3);
        for (Constraints c : constraints) {
            gc.strokeLine(c.p1.position.x, c.p1.position.y,
                    c.p2.position.x, c.p2.position.y);
        }

        // draw heavy weight (last particle)
        VerletParticle bottom = particles.get(particles.size() - 1);
        gc.setFill(Color.BLACK);
        gc.fillOval(bottom.position.x - 12, bottom.position.y - 12,
                24, 24);   // weight ball

        gc.setStroke(Color.WHITE);
        gc.strokeOval(bottom.position.x - 12, bottom.position.y - 12,
                24, 24);

        // anchor
        gc.setFill(Color.BLUE);
        gc.fillOval(particles.get(0).position.x - 6,
                particles.get(0).position.y - 6, 12, 12);

        // === DEBUG: Velocity vectors (RED) ===
        gc.setStroke(Color.RED);
        gc.setLineWidth(2);
        for (VerletParticle p : particles) {
            Vec2 vel = p.position.sub(p.prevposition); // velocity
            double scale = 3.0;  // length multiplier for visibility

            double x1 = p.position.x;
            double y1 = p.position.y;
            double x2 = p.position.x + vel.x * scale;
            double y2 = p.position.y + vel.y * scale;

            gc.strokeLine(x1, y1, x2, y2);
        }

        // === DEBUG: collision normals (GREEN) ===
        gc.setStroke(Color.GREEN);
        gc.setLineWidth(2);
        for (double[] n : debugNormals) {
            gc.strokeLine(n[0], n[1], n[2], n[3]);
            // draw tip circle
            gc.fillOval(n[2] - 3, n[3] - 3, 6, 6);
        }

        // === DEBUG: tangent / sliding vectors (ORANGE) ===
        gc.setStroke(Color.ORANGE);
        gc.setLineWidth(3);
        for (double[] t : debugTangents) {
            gc.strokeLine(t[0], t[1], t[2], t[3]);
            // tip marker for clarity
            gc.fillOval(t[2] - 4, t[3] - 4, 8, 8);
        }

        // === DEBUG: reflected bounce vectors (BLUE - bold & tip) ===
        gc.setStroke(Color.BLUE);
        gc.setLineWidth(3.5);
        for (double[] r : debugReflected) {
            gc.strokeLine(r[0], r[1], r[2], r[3]);
            // bold tip
            gc.setFill(Color.BLUE);
            gc.fillOval(r[2] - 4, r[3] - 4, 8, 8);
        }
    }

    double distance(double x1, double y1, double x2, double y2) {
        return Math.sqrt((x2 - x1) *
                (x2 - x1) + (y2 - y1) * (y2 - y1));
    }

    public static void main(String[] args) {
        launch(args);
    }
}