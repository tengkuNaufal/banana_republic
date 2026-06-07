package org.banana_republic.gui.board;

public final class HexLayout {

    public final double size;
    public final double cx;
    public final double cy;

    private final double hexW;
    private final double hexH;

    public HexLayout(double size, double centerX, double centerY) {
        this.size = size;
        this.cx   = centerX;
        this.cy   = centerY;
        this.hexW = size * 2.0;
        this.hexH = Math.sqrt(3.0) * size;
    }

    public double[] tileCenter(int x, int y) {
        double px = cx + x * (hexW * 0.75);
        double py = cy - (y + x * 0.5) * hexH;
        return new double[]{px, py};
    }

    public double[][] hexCorners(double px, double py) {
        double[][] corners = new double[6][2];
        for (int i = 0; i < 6; i++) {
            double angle = Math.toRadians(60.0 * i);
            corners[i][0] = px + size * Math.cos(angle);
            corners[i][1] = py + size * Math.sin(angle);
        }
        return corners;
    }

    public double[] hexCornersX(double px, double py) {
        double[][] c = hexCorners(px, py);
        double[] xs = new double[6];
        for (int i = 0; i < 6; i++) xs[i] = c[i][0];
        return xs;
    }

    public double[] hexCornersY(double px, double py) {
        double[][] c = hexCorners(px, py);
        double[] ys = new double[6];
        for (int i = 0; i < 6; i++) ys[i] = c[i][1];
        return ys;
    }

    public boolean containsPoint(double px, double py, double mx, double my) {
        double dx = Math.abs(mx - px);
        double dy = Math.abs(my - py);
        if (dx > hexW * 0.5) return false;
        if (dy > hexH * 0.5) return false;
        return (hexH * 0.5 * hexW * 0.5 - hexH * 0.5 * dx - hexW * 0.25 * dy) >= 0;
    }

    public double[] harborLabelPos(double px, double py, double directionAngleDeg) {
        double rad  = Math.toRadians(directionAngleDeg);
        double dist = size * 1.85;
        return new double[]{
            px + dist * Math.cos(rad),
            py + dist * Math.sin(rad)
        };
    }
}