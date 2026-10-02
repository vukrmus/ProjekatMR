package com.example.projekatmr;

import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase;
import org.osmdroid.tileprovider.tilesource.TileSourcePolicy;
import org.osmdroid.util.MapTileIndex;

public class MapUtils {

    private static final String[] ESRI_BASE_URLS = new String[]{
            "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/"
    };

    private static final OnlineTileSourceBase ESRI_STREET = new OnlineTileSourceBase(
            "EsriStreet",
            0, 19, 256, "",
            ESRI_BASE_URLS,
            "Tiles © Esri",
            new TileSourcePolicy(2,
                    TileSourcePolicy.FLAG_NO_BULK
                            | TileSourcePolicy.FLAG_NO_PREVENTIVE)) {
        @Override
        public String getTileURLString(final long tileIndex) {
            return getBaseUrl()
                    + MapTileIndex.getZoom(tileIndex) + "/"
                    + MapTileIndex.getY(tileIndex) + "/"
                    + MapTileIndex.getX(tileIndex);
        }
    };

    public static OnlineTileSourceBase getOsmStandard() {
        return ESRI_STREET;
    }
}
