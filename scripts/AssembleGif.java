import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.awt.image.IndexColorModel;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageTypeSpecifier;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.metadata.IIOMetadataNode;

/**
 * Makes one GIF from the numbered pictures in a folder, whose file "times" has the milliseconds of each on a line of its
 * own. All share one set of colours, so nothing flickers, and each holds only what changed since the last.
 */
class AssembleGif {
    private static final int MOST_COLOURS = 256;
    private static final int LONGEST_MILLISECONDS = 15_000;
    private static final int MOST_BYTES = 3_000_000;
    private static final String FORMAT = "javax_imageio_gif_image_1.0";

    public static void main(String[] arguments) throws IOException {
        Path folder = Path.of(arguments[0]);
        File output = new File(arguments[1]);
        List<Integer> times = Files.readAllLines(folder.resolve("times")).stream().map(Integer::parseInt).toList();
        int total = times.stream().mapToInt(Integer::intValue).sum();
        if (total > LONGEST_MILLISECONDS) throw new IllegalStateException("too long: " + total + " ms");
        List<BufferedImage> pictures = new ArrayList<>();
        for (int index = 0; index < times.size(); index++) {
            pictures.add(ImageIO.read(folder.resolve("%03d.png".formatted(index)).toFile()));
        }
        IndexColorModel colours = coloursOf(pictures);
        Map<Integer, Integer> nearest = new HashMap<>();
        var writer = ImageIO.getImageWritersByFormatName("gif").next();
        output.delete();
        try (var stream = ImageIO.createImageOutputStream(output)) {
            writer.setOutput(stream);
            writer.prepareWriteSequence(null);
            for (int index = 0; index < pictures.size(); index++) {
                BufferedImage picture = pictures.get(index);
                Rectangle part = index == 0
                    ? new Rectangle(picture.getWidth(), picture.getHeight())
                    : changeBetween(pictures.get(index - 1), picture);
                BufferedImage indexed = new BufferedImage(part.width, part.height, BufferedImage.TYPE_BYTE_INDEXED, colours);
                for (int y = 0; y < part.height; y++) {
                    for (int x = 0; x < part.width; x++) {
                        int colour = picture.getRGB(part.x + x, part.y + y) & 0xFFFFFF;
                        int entry = nearest.computeIfAbsent(colour, wanted -> nearestEntry(colours, wanted));
                        indexed.getRaster().setSample(x, y, 0, entry);
                    }
                }
                IIOMetadata details = writer.getDefaultImageMetadata(new ImageTypeSpecifier(indexed), null);
                describe(details, part, times.get(index), index == 0);
                writer.writeToSequence(new IIOImage(indexed, null, details), null);
            }
            writer.endWriteSequence();
        }
        if (output.length() > MOST_BYTES) throw new IllegalStateException("too big: " + output.length() + " bytes");
        System.out.printf("%d pictures, %.1f seconds, %,d bytes%n", pictures.size(), total / 1000.0, output.length());
    }

    /** The most used colours. Alike ones count together, and are represented by the most used of them. */
    private static IndexColorModel coloursOf(List<BufferedImage> pictures) {
        Map<Integer, Map<Integer, Integer>> uses = new HashMap<>();
        for (BufferedImage picture : pictures) {
            for (int pixel : picture.getRGB(0, 0, picture.getWidth(), picture.getHeight(), null, 0, picture.getWidth())) {
                uses.computeIfAbsent(pixel & 0xF0F0F0, unused -> new HashMap<>()).merge(pixel & 0xFFFFFF, 1, Integer::sum);
            }
        }
        List<Integer> chosen = uses.values().stream()
            .sorted((one, other) -> Integer.compare(sum(other), sum(one)))
            .limit(MOST_COLOURS)
            .map(alike -> alike.entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow().getKey())
            .toList();
        int[] entries = new int[MOST_COLOURS];
        for (int index = 0; index < chosen.size(); index++) entries[index] = chosen.get(index);
        return new IndexColorModel(8, MOST_COLOURS, entries, 0, false, -1, java.awt.image.DataBuffer.TYPE_BYTE);
    }

    private static int sum(Map<Integer, Integer> uses) {
        return uses.values().stream().mapToInt(Integer::intValue).sum();
    }

    private static int nearestEntry(IndexColorModel colours, int wanted) {
        int best = 0;
        int smallest = Integer.MAX_VALUE;
        for (int entry = 0; entry < MOST_COLOURS; entry++) {
            int red = colours.getRed(entry) - (wanted >> 16 & 255);
            int green = colours.getGreen(entry) - (wanted >> 8 & 255);
            int blue = colours.getBlue(entry) - (wanted & 255);
            int distance = red * red + green * green + blue * blue;
            if (distance < smallest) {
                smallest = distance;
                best = entry;
            }
        }
        return best;
    }

    private static Rectangle changeBetween(BufferedImage before, BufferedImage after) {
        Rectangle change = null;
        for (int y = 0; y < after.getHeight(); y++) {
            for (int x = 0; x < after.getWidth(); x++) {
                if (before.getRGB(x, y) == after.getRGB(x, y)) continue;
                Rectangle pixel = new Rectangle(x, y, 1, 1);
                change = change == null ? pixel : change.union(pixel);
            }
        }
        return change == null ? new Rectangle(1, 1) : change;
    }

    private static void describe(IIOMetadata details, Rectangle part, int milliseconds, boolean isFirst) throws IOException {
        var root = (IIOMetadataNode) details.getAsTree(FORMAT);
        var place = child(root, "ImageDescriptor");
        place.setAttribute("imageLeftPosition", String.valueOf(part.x));
        place.setAttribute("imageTopPosition", String.valueOf(part.y));
        var control = child(root, "GraphicControlExtension");
        control.setAttribute("disposalMethod", "doNotDispose");
        control.setAttribute("userInputFlag", "FALSE");
        control.setAttribute("transparentColorFlag", "FALSE");
        control.setAttribute("transparentColorIndex", "0");
        control.setAttribute("delayTime", String.valueOf(milliseconds / 10));
        if (isFirst) {
            var repeat = new IIOMetadataNode("ApplicationExtension");
            repeat.setAttribute("applicationID", "NETSCAPE");
            repeat.setAttribute("authenticationCode", "2.0");
            repeat.setUserObject(new byte[] {1, 0, 0}); // Without end.
            child(root, "ApplicationExtensions").appendChild(repeat);
        }
        details.setFromTree(FORMAT, root);
    }

    private static IIOMetadataNode child(IIOMetadataNode root, String name) {
        for (var node = root.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node.getNodeName().equals(name)) return (IIOMetadataNode) node;
        }
        var created = new IIOMetadataNode(name);
        root.appendChild(created);
        return created;
    }
}
