package de.uniks.stp25.settletp.model;

public class HexEdge {

    public int x;
    public int y;
    public int z;
    public int side;
    
    public static HexEdge genericHexEdge(int x, int y, int z, int side) {
        HexEdge edge = new HexEdge();
        edge.x = x;
        edge.y = y;
        edge.z = z;
        edge.side = side;
        switch (side) {
            case 1: {
                edge.side = 7;
                edge.y = y+1;
                edge.z = z-1;
            }
            case 5: {
                edge.side = 11;
                edge.x = x+1;
                edge.z = z-1;
            }
            case 9: {
                edge.side = 3;
                edge.x = x-1;
                edge.y = y+1;
            }
        }
        return edge;
    }

    public boolean equalsBuilding(Building road) {
        HexEdge roadEdge = genericHexEdge(road.x(), road.y(), road.z(), road.side());
        return this.x == roadEdge.x && this.y == roadEdge.y && this.z == roadEdge.z && this.side == roadEdge.side;
    }
}
