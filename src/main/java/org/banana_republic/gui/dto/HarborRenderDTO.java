package org.banana_republic.gui.dto;

import java.util.Collections;
import java.util.List;

public record HarborRenderDTO(
    String label,
    double px,
    double py,
    List<double[]> accessPoints
) {
    public HarborRenderDTO(String label, double px, double py) {
        this(label, px, py, Collections.emptyList());
    }
}
