package porter.awt.image;

public class DataBufferInt extends DataBuffer {
    private final int[] data;

    DataBufferInt(int[] data) {
        this.data = data;
    }

    public int[] getData() {
        return data;
    }
}
