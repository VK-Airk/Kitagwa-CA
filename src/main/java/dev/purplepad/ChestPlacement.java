package dev.purplepad;

/** Store the fraction of free space so either screen edge stays pinned on resize. */
final class ChestPlacement {
    private static final int MARGIN = 4;
    int x, y;
    private int width, height, grabX, grabY;
    boolean dragging, resizing, visible;
    private int startX, startY;

    boolean grip(double mx, double my) {
        return contains(mx,my) && mx >= x + width - 11 && my >= y + height - 11;
    }

    boolean heightChanged(double my) { return Math.abs(my-startY) >= 4; }

    int resizedWidth(double mx, int sw, float scale) {
        return Math.clamp(Math.round((grabX + (int)mx - startX)/scale), 134, Math.max(134, Math.min(360, (int)((sw-x-MARGIN)/scale))));
    }

    int resizedRows(double my, int sh, int base, int stride,float scale) {
        int rows = Math.round(((grabY + (int)my - startY)/scale - base)/stride);
        return Math.clamp(rows, 1, Math.max(1, Math.min(54,(int)(((sh-y-MARGIN)/scale-base)/stride))));
    }

    private static int travel(int screen, int size) {
        return Math.max(0, screen - size - 2*MARGIN);
    }

    private static int coordinate(int saved, int fallback, int free) {
        int value = saved < 0 ? fallback : MARGIN + Math.round(free * Math.min(1000, saved) / 1000f);
        return Math.clamp(value, MARGIN, MARGIN + free);
    }

    void place(int sw, int sh, int w, int h, int autoX, int autoY, int savedX, int savedY) {
        width = w;
        height = h;
        x = coordinate(dragging ? -1 : savedX, dragging ? x : autoX, travel(sw,w));
        y = coordinate(dragging ? -1 : savedY, dragging ? y : autoY, travel(sh,h));
        visible = true;
    }

    boolean contains(double mx, double my) {
        return visible && mx >= x && my >= y && mx < x + width && my < y + height;
    }

    boolean begin(double mx, double my) {
        if (!contains(mx,my)) return false;
        resizing = grip(mx,my);
        startX = (int)mx;
        startY = (int)my;
        grabX = resizing ? width : startX - x;
        grabY = resizing ? height : startY - y;
        dragging = true;
        return true;
    }

    void move(double mx, double my, int sw, int sh) {
        if (!dragging || resizing) return;
        x = coordinate(-1,(int)mx-grabX,travel(sw,width));
        y = coordinate(-1,(int)my-grabY,travel(sh,height));
    }

    int savedX(int sw) { return Math.round((x-MARGIN)*1000f/Math.max(1,travel(sw,width))); }
    int savedY(int sh) { return Math.round((y-MARGIN)*1000f/Math.max(1,travel(sh,height))); }
}
