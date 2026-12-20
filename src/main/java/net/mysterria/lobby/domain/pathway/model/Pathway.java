package net.mysterria.lobby.domain.pathway.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import org.bukkit.NamespacedKey;
import org.bukkit.util.Vector;

import java.util.List;

@Data
@AllArgsConstructor
public class Pathway {

    private final String id;
    private final String name;
    private final String color;
    private final String theme;
    private final NamespacedKey uniquenessModel;
    private final String characteristicTexture;
    private Vector artifact;
    private final List<String> sequences;
    private final String holder;
    private final float previewScale;

    public String sequence(int number) {
        return sequences.get(9 - number);
    }
}
