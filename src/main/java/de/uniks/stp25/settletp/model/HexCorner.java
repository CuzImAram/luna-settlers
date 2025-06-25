package de.uniks.stp25.settletp.model;

import de.uniks.stp25.settletp.util.*;
import de.uniks.stp25.settletp.util.HexGridUtil.*;
import javafx.geometry.*;

public class HexCorner {

    public int x;
    public int y;
    public int z;
    public int side;

    public HexCorner(int x, int y, int z, int harborSide, int pos) {
        this.side = pos;
        this.x = x;
        this.y = y;
        this.z = z;
        switch (harborSide) {
            case 1: {
                if(pos == 6) {
                    this.x = x+1;
                    this.z = z-1;
                }
                break;
            }
            case 3: {
                if(pos == 6) {
                    this.x = x+1;
                    this.z = z-1;
                } else {
                    this.y = y-1;
                    this.z = z+1;
                }
                break;
            }
            case 5: {
                if(pos == 0) {
                    this.y = y-1;
                    this.z = z+1;
                }
                break;
            }
            case 7: {
                if(pos == 0) {
                    this.x = x-1;
                    this.z = z+1;
                }
                break;
            }
            case 9: {
                if(pos == 0) {
                    this.x = x-1;
                    this.z = z+1;
                } else {
                    this.y = y+1;
                    this.z = z-1;
                }
                break;
            }
            case 11: {
                if(pos == 6) {
                    this.y = y+1;
                    this.z = z-1;
                }
                break;
            }
        }
    }

    public Point2D toCartesian(double size, Point2D origin) {
        double offset = side == 0 ? 1 : -1;
        double px = origin.getX() + size * (Math.sqrt(3) * z + (Math.sqrt(3) / 2) * x);
        double py = origin.getY() + size * ((3.0 / 2 * x) + offset);
        return new Point2D(px, py);
    }

    public Point2D getRenderPosition(double size, Point2D origin) {
        Axial a = new Axial(x, z);
        Point2D coords = HexGridUtil.axialToPixel(a, size);
        double offset = side == 0 ? -size : size;
        return new Point2D(coords.getX() + origin.getX(), coords.getY() + origin.getY() + offset);
    }

    @Override
    public String toString() {
        return "x: " + x + " y: " + y + " z: " + z + " s: " + side;
    }
}
