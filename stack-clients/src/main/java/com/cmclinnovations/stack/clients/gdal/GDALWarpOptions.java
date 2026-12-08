package com.cmclinnovations.stack.clients.gdal;

public class GDALWarpOptions extends GDALOptions<GDALWarpOptions> {

    public GDALWarpOptions() {
        super("gdalwarp");
    }

    @Override
    protected GDALWarpOptions self() {
        return this;
    }
}
