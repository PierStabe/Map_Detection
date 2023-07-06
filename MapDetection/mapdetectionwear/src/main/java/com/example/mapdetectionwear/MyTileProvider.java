package com.example.mapdetectionwear;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.util.Log;

import androidx.annotation.Nullable;

import com.example.mapdetectionwear.model.WifiData;
import com.google.android.gms.maps.model.Tile;
import com.google.android.gms.maps.model.TileProvider;

import java.io.ByteArrayOutputStream;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

public class MyTileProvider implements TileProvider {
    private static final int TILE_SIZE_DP = 256;
    private final float scaleFactor;
    private final Bitmap borderTile;
    private List<WifiData> dataList;

    private static final double[] TILES_ORIGIN = {-20037508.34789244, 20037508.34789244};
    // Size of square world map in meters, using WebMerc projection.
    private static final double MAP_SIZE = 20037508.34789244 * 2;
    private static final double ORIGIN_SHIFT = Math.PI * 6378137d;
    private final int zoomMin = 5;
    private boolean dataInRange = false;
    private int actualZoom = 12; // zoom when app is opened
    private static int gridSize = 4;

    public MyTileProvider(Context context, List<WifiData> dataList) {
        this.dataList = dataList;


        /* Scale factor based on density, with a 0.6 multiplier to increase tile generation
         * speed */
        scaleFactor = context.getResources().getDisplayMetrics().density * 0.6f;
        Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderTile = Bitmap.createBitmap((int) (TILE_SIZE_DP * scaleFactor),
                (int) (TILE_SIZE_DP * scaleFactor), android.graphics.Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(borderTile);
        canvas.drawRect(0, 0, TILE_SIZE_DP * scaleFactor, TILE_SIZE_DP * scaleFactor,
                borderPaint);
    }


    @Override
    public Tile getTile(int x, int y, int zoom) {
        Bitmap coordTile = null;
        int color = Color.TRANSPARENT;


        // draw the Tile
        coordTile = drawTileGrid(x, y, zoom);


        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        coordTile.compress(Bitmap.CompressFormat.PNG, 0, stream);
        byte[] bitmapData = stream.toByteArray();
        return new Tile((int) (TILE_SIZE_DP * scaleFactor),
                (int) (TILE_SIZE_DP * scaleFactor), bitmapData);
    }

    public Bitmap drawTileGrid(int x, int y, int zoom) {
        // Synchronize copying the bitmap to avoid a race condition in some devices.
        Bitmap copy = null;
        synchronized (borderTile) {
            copy = borderTile.copy(Bitmap.Config.ARGB_8888, true);
        }
        int alpha = 120; // transparency
        Canvas canvas = new Canvas(copy);
        int color;

        int tileSize = (int) (TILE_SIZE_DP * scaleFactor);
        int cellSize = tileSize / gridSize;
        Paint mTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mTextPaint.setTextAlign(Paint.Align.CENTER);
        mTextPaint.setTextSize(18 * scaleFactor);

        return copy;
    }



}
