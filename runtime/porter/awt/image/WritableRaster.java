package porter.awt.image;

public class WritableRaster extends Raster {
    private final int[] data;

    WritableRaster(int[] data) {
        this.data = data;
    }

    public DataBuffer getDataBuffer() {
        return new DataBufferInt(data);
    }
}
