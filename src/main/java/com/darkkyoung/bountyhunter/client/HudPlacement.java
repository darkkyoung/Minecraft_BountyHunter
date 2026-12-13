package com.darkkyoung.bountyhunter.client;

record HudPlacement(double horizontal, double vertical, double scale) {
    static final int WIDTH = 234;
    static final int HEIGHT = 42;
    static final int EDGE = 7;
    static final int BOTTOM = 65;
    static final double MIN_SCALE = 0.65;
    static final double MAX_SCALE = 1.6;
    static final HudPlacement DEFAULT = new HudPlacement(0.5, 0, 1);

    HudPlacement {
        horizontal = bound(horizontal, 0, 1, 0.5);
        vertical = bound(vertical, 0, 1, 0);
        scale = bound(scale, MIN_SCALE, MAX_SCALE, 1);
    }

    record Box(int x, int y, int width, int height, float scale) {
        int right() { return x + width; }
        int bottom() { return y + height; }
        boolean contains(double px, double py) { return px >= x && px < right() && py >= y && py < bottom(); }
        Box atY(int newY) { return new Box(x, newY, width, height, scale); }
    }

    Box box(int width, int height) {
        float size = (float) Math.min(scale, Math.min(Math.max(1, width - 2 * EDGE) / (double) WIDTH,
                Math.max(1, height - EDGE - BOTTOM) / (double) HEIGHT));
        int w = (int) Math.ceil(WIDTH * (double) size - 1e-4), h = (int) Math.ceil(HEIGHT * (double) size - 1e-4);
        return new Box(EDGE + (int) Math.round(horizontal * Math.max(0, width - 2 * EDGE - w)),
                       EDGE + (int) Math.round(vertical * Math.max(0, height - EDGE - BOTTOM - h)),
                       w, h, size);
    }

    HudPlacement at(double x, double y, int width, int height) {
        var size = box(width, height);
        return new HudPlacement((x - EDGE) / Math.max(1, width - 2 * EDGE - size.width()),
                (y - EDGE) / Math.max(1, height - EDGE - BOTTOM - size.height()), scale);
    }

    HudPlacement snappedAt(double x, double y, int width, int height) {
        var b = box(width, height);
        double horizontalTravel = Math.max(0, width - 2 * EDGE - b.width());
        double verticalTravel = Math.max(0, height - EDGE - BOTTOM - b.height());
        double nx = snap(x - EDGE, horizontalTravel), ny = snap(y - EDGE, verticalTravel);
        return at(nx + EDGE, ny + EDGE, width, height);
    }

    private static double snap(double value, double travel) {
        for (double fraction : new double[]{0, 0.5, 1}) {
            double target = fraction * travel;
            if (Math.abs(value - target) <= 6) return target;
        }
        return value;
    }

    HudPlacement resized(double size, int width, int height) {
        var before = box(width, height);
        return new HudPlacement(horizontal, vertical, size).at(before.x(), before.y(), width, height);
    }

    private static double bound(double v, double min, double max, double fallback) {
        return Double.isFinite(v) ? Math.max(min, Math.min(max, v)) : fallback;
    }
}
