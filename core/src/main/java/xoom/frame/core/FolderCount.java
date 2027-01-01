package xoom.frame.core;

/** A folder that can be chosen, and how many photos it has. */
public class FolderCount {
    /** Path inside the storage of the tablet, like the one in FrameSettings. */
    public final String path;
    public final int photos;

    public FolderCount(String path, int photos) {
        this.path = path;
        this.photos = photos;
    }

    /** The number of photos as it is read on the screen, next to the path. */
    public String photosText() {
        return photos + (photos == 1 ? " foto" : " fotos");
    }
}
