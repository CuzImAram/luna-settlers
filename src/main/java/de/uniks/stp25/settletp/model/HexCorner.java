package de.uniks.stp25.settletp.model;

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
                    this.y = y-1;
                    this.z = z+1;
                }
            }
            case 3: {
                if(pos == 0) {
                    this.x = x+1;
                    this.z = z-1;
                } else {
                    this.y = y-1;
                    this.z = z+1;
                }
            }
            case 5: {
                if(pos == 0) {
                    this.x = x+1;
                    this.z = z-1;
                }
            }
            case 7: {
                if(pos == 0) {
                    this.y = y+1;
                    this.z = z-1;
                }
            }
            case 9: {
                if(pos == 0) {
                    this.y = y+1;
                    this.z = z-1;
                } else {
                    this.x = x-1;
                    this.z = z+1;
                }
            }
            case 11: {
                if(pos == 6) {
                    this.x = x-1;
                    this.z = z+1;
                }
            }
        }
    }

    @Override
    public String toString() {
        return "x: " + x + " y: " + y + " z: " + z + " s: " + side;
    }
}
