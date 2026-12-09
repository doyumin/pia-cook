package pia.cooking.station;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;

record StationType(String id, String name, Material material, StationLayout layout, NamespacedKey model) {
}
