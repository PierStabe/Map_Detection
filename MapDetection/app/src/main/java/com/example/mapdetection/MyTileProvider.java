package com.example.mapdetection;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Point;
import android.graphics.Rect;
import android.util.Log;

import com.example.mapdetection.model.entities.DbData;
import com.example.mapdetection.model.entities.WifiData;
import com.google.android.gms.maps.model.Tile;
import com.google.android.gms.maps.model.TileProvider;

import java.io.ByteArrayOutputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class MyTileProvider implements TileProvider {
    private static final int TILE_SIZE_DP = 256;
    private final float scaleFactor;
    private final Bitmap borderTile;

    private static final double[] TILES_ORIGIN = {-20037508.34789244, 20037508.34789244};
    // Size of square world map in meters, using WebMerc projection.
    private static final double MAP_SIZE = 20037508.34789244 * 2;
    private static final double ORIGIN_SHIFT = Math.PI * 6378137d;

    private MainActivityInterface mainActivityInterface;
    List<? extends DbData> dataList;
    String signalName;
    private Map<Point, Bitmap> tileCache;
    Map<TileDataInfo, Double[]> tilesList;
    int indexSum = 0;
    int indexCount = 1;
    final int zoomMin = 5;


    public MyTileProvider(Context context, List<? extends DbData> dataList, String signalName, MainActivityInterface mainActivityInterface) {
        this.dataList = dataList;
        this.mainActivityInterface = mainActivityInterface;
        this.signalName = signalName;
        this.tilesList = new HashMap<>();
        this.tileCache = new HashMap<>();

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

    /**
     * for each sensor measurement, get the Tile correspondent
     * in tilesList: match every Tile with its measurements (sum of measurements val and number of measurements done)
     * */
    public void splitDataInRange(int zoom, int gridSize) {

        for(DbData data : dataList) {
            double dataRegistered = data.getVal();
            //Log.d("GET TILE", "Data: " + data.getLat() + ", " + data.getLng() + " Val: " + dataRegistered);

            // convert geographic coordinates into meters and get (x,y) of the Tile
            double convertedLat = inMetersLatCoordinate(data.getLat());
            double convertedLng = inMetersLngCoordinate(data.getLng());

            TileDataInfo tileFound = getSubTileByCoordinate(convertedLng, convertedLat, zoom, gridSize);
            //Log.d("TILE FOUND", "Tile: " + tileFound.getTileX() + ", " + tileFound.getTileY() + ", " + tileFound.getTileZoom());

            if(tilesList.containsKey(tileFound)) {
                Double[] tileData = tilesList.get(tileFound);
                //Log.d("TILE IN LIST", String.valueOf(tileData));
                tileData[indexSum] += dataRegistered;
                tileData[indexCount] += 1;
                tilesList.put(tileFound, tileData);
                //Log.d("TILE IN LIST UPDATED", String.valueOf(tileData));
            } else {
                Double[] tileData = new Double[2];
                tileData[indexSum] = dataRegistered;
                tileData[indexCount] = 1.0;
                tilesList.put(tileFound, tileData);
                Log.d("TILE added to list", tileFound.toString());
            }

        }
    }

    /*
    @Override
    public Tile getTile(int x, int y, int zoom) {
        Point tileCoordinate = new Point(x, y);

        if (tileCache.containsKey(tileCoordinate)) {
            Bitmap cachedTile = tileCache.get(tileCoordinate);
            ByteArrayOutputStream stream = new ByteArrayOutputStream();
            cachedTile.compress(Bitmap.CompressFormat.PNG, 0, stream);
            byte[] bitmapData = stream.toByteArray();
            return new Tile((int) (TILE_SIZE_DP * scaleFactor),
                    (int) (TILE_SIZE_DP * scaleFactor), bitmapData);
        } else {
            Log.d("GET TILE", "draw the new tile");

            splitDataInRange(zoom);

            Bitmap coordTile;
            int color = Color.TRANSPARENT;

            TileDataInfo actualTile = new TileDataInfo(x, y, zoom);
            if(tilesList.containsKey(actualTile)) {
                Double[] dataVal = tilesList.get(actualTile);
                double averageVal = dataVal[indexSum] / dataVal[indexCount];
                // convert into color
                color = mainActivityInterface.splitDataInRange((int) averageVal, signalName);
            }

            coordTile = drawTileCoordsColor(x, y, zoom, color);
            tileCache.put(tileCoordinate, coordTile);

            ByteArrayOutputStream stream = new ByteArrayOutputStream();
            coordTile.compress(Bitmap.CompressFormat.PNG, 0, stream);
            byte[] bitmapData = stream.toByteArray();
            return new Tile((int) (TILE_SIZE_DP * scaleFactor),
                    (int) (TILE_SIZE_DP * scaleFactor), bitmapData);
        }
    }*/


    @Override
    public Tile getTile(int x, int y, int zoom) {
        Bitmap coordTile = null;
        int color = Color.TRANSPARENT;
        int gridSize = 4;

        // match data and color tiles only for zoom > 5
        if(zoom > zoomMin) {
            splitDataInRange(zoom, gridSize);
        }


        // draw the Tile
        /*if(zoom > 11) {
            coordTile = drawTileGrid(x, y, zoom, 4, Color.TRANSPARENT);
        } else {
            coordTile = drawTileGrid(x, y, zoom, 2, Color.TRANSPARENT);
        }*/
        coordTile = drawTileGrid(x, y, zoom, gridSize);


        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        coordTile.compress(Bitmap.CompressFormat.PNG, 0, stream);
        byte[] bitmapData = stream.toByteArray();
        return new Tile((int) (TILE_SIZE_DP * scaleFactor),
                (int) (TILE_SIZE_DP * scaleFactor), bitmapData);
    }



    public Bitmap drawTileColor(int x, int y, int zoom, int color) {
        // Synchronize copying the bitmap to avoid a race condition in some devices.
        Bitmap copy = null;
        synchronized (borderTile) {
            copy = borderTile.copy(android.graphics.Bitmap.Config.ARGB_8888, true);
        }
        int alpha = 120; // transparency
        Canvas canvas = new Canvas(copy);
        //canvas.drawColor(color);
        if(color != Color.TRANSPARENT) {
            canvas.drawARGB(alpha, Color.red(color), Color.green(color), Color.blue(color));
        }

        String tileCoords = "(" + x + ", " + y + ")";
        String zoomLevel = "zoom = " + zoom;
        /* Paint is not thread safe. */
        Paint mTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mTextPaint.setTextAlign(Paint.Align.CENTER);
        mTextPaint.setTextSize(18 * scaleFactor);
        canvas.drawText(tileCoords, TILE_SIZE_DP * scaleFactor / 2,
                TILE_SIZE_DP * scaleFactor / 2, mTextPaint);
        canvas.drawText(zoomLevel, TILE_SIZE_DP * scaleFactor / 2,
                TILE_SIZE_DP * scaleFactor * 2 / 3, mTextPaint);
        return copy;
    }

    public Bitmap drawTileGrid(int x, int y, int zoom, int gridSize, int color) {
        // Synchronize copying the bitmap to avoid a race condition in some devices.
        Bitmap copy = null;
        synchronized (borderTile) {
            copy = borderTile.copy(Bitmap.Config.ARGB_8888, true);
        }
        int alpha = 120; // transparency
        Canvas canvas = new Canvas(copy);
        if (color != Color.TRANSPARENT) {
            canvas.drawARGB(alpha, Color.red(color), Color.green(color), Color.blue(color));
        }

        int tileSize = (int) (TILE_SIZE_DP * scaleFactor);
        int cellSize = tileSize / gridSize;
        Paint mTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mTextPaint.setTextAlign(Paint.Align.CENTER);
        mTextPaint.setTextSize(18 * scaleFactor);

        String zoomLevel = "zoom = " + zoom;

        for (int row = 0; row < gridSize; row++) {
            for (int col = 0; col < gridSize; col++) {
                int cellLeft = col * cellSize;
                int cellTop = row * cellSize;
                int cellRight = cellLeft + cellSize;
                int cellBottom = cellTop + cellSize;

                Rect cellRect = new Rect(cellLeft, cellTop, cellRight, cellBottom);

                Paint cellPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                cellPaint.setStyle(Paint.Style.STROKE);
                cellPaint.setStrokeWidth(1);
                cellPaint.setColor(Color.BLACK);
                canvas.drawRect(cellRect, cellPaint);

                String cellCoords = "(" + (x * gridSize + col) + ", " + (y * gridSize + row) + ")";
                canvas.drawText(cellCoords, cellLeft + cellSize / 2, cellTop + cellSize / 2, mTextPaint);
                canvas.drawText(zoomLevel, cellLeft + cellSize / 2, cellTop + cellSize * 2 / 3, mTextPaint);

            }
        }
        return copy;
    }


    public Bitmap drawTileGrid(int x, int y, int zoom, int gridSize) {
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

        // in every Tile, create a Grid [gridSize:gridSize]
        if(zoom > zoomMin) {
            for (int row = 0; row < gridSize; row++) {
                for (int col = 0; col < gridSize; col++) {

                    // (x, y) of the subCell
                    int xSubCell = x * gridSize + col;
                    int ySubCell = y * gridSize + row;

                    TileDataInfo actualTile = new TileDataInfo(xSubCell, ySubCell, zoom);

                    //if the current Tile has measurements, calculate the Average Val of measurements and Get the relative Color
                    if(tilesList.containsKey(actualTile)) {
                        Double[] dataVal = tilesList.get(actualTile);
                        double averageVal = dataVal[indexSum] / dataVal[indexCount];
                        // convert into color
                        color = mainActivityInterface.splitDataInRange((int) averageVal, signalName);
                    } else {
                        color = Color.TRANSPARENT;
                    }

                    // draw the Sub-Rectangle
                    int cellLeft = col * cellSize;
                    int cellTop = row * cellSize;
                    int cellRight = cellLeft + cellSize;
                    int cellBottom = cellTop + cellSize;
                    Rect cellRect = new Rect(cellLeft, cellTop, cellRight, cellBottom);

                    Paint cellPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                    if(color == Color.TRANSPARENT) {
                        cellPaint.setStyle(Paint.Style.STROKE);
                        cellPaint.setColor(Color.GRAY);
                    } else {
                        cellPaint.setStyle(Paint.Style.FILL);
                        cellPaint.setARGB(alpha, Color.red(color), Color.green(color), Color.blue(color));
                    }
                    cellPaint.setStrokeWidth(0.5F);
                    canvas.drawRect(cellRect, cellPaint);

                    String cellCoords = "(" + (x * gridSize + col) + ", " + (y * gridSize + row) + ")";
                    //canvas.drawText(cellCoords, cellLeft + cellSize / 2, cellTop + cellSize / 2, mTextPaint);
                    //canvas.drawText(zoomLevel, cellLeft + cellSize / 2, cellTop + cellSize * 2 / 3, mTextPaint);

                }
            }
        }

        return copy;
    }



    /**
     * Transform the y map meter in y coordinate
     *
     * @param latitude the latitude of map
     * @return meters of y coordinate
     */
    public static double inMetersLatCoordinate(double latitude) {
        if (latitude < 0) {
            return -inMetersLatCoordinate(-latitude);
        }
        return (Math.log(Math.tan((90d + latitude) * Math.PI / 360d)) / (Math.PI / 180d)) * ORIGIN_SHIFT / 180d;
    }
    /**
     * Transform the x map meter in x cordinate
     *
     * @param longitude the longitude of map
     * @return meters of x cordinate
     */
    public static double inMetersLngCoordinate(double longitude) {
        return longitude * ORIGIN_SHIFT / 180.0;
    }

    /**
     * Get the Tile from x and y coordinates
     *
     * @param pointX    x of the map (Lng)
     * @param pointY    y of the map (Lat)
     * @param zoomLevel zoom of Tile
     * @return the relative TileDataInfo
     */
    public static TileDataInfo getTileByCoordinate(double pointX, double pointY, int zoomLevel) {
        final double tileDim = MAP_SIZE / Math.pow(2d, zoomLevel);

        final int tileX = (int) ((pointX - TILES_ORIGIN[0]) / tileDim);
        final int tileY = (int) ((TILES_ORIGIN[1] - pointY) / tileDim);

        return new TileDataInfo(tileX, tileY, zoomLevel);
    }
    public static TileDataInfo getSubTileByCoordinate(double pointX, double pointY, int zoomLevel, int gridSize) {
        double tileDim = MAP_SIZE / Math.pow(2d, zoomLevel);
        tileDim = tileDim / gridSize;

        int tileX = (int) ((pointX - TILES_ORIGIN[0]) / tileDim);
        int tileY = (int) ((TILES_ORIGIN[1] - pointY) / tileDim);
        //tileX = tileX * gridSize;
        //tileY = tileY * gridSize;


        return new TileDataInfo(tileX, tileY, zoomLevel);
    }

    /**
     * Class that represent a Tile
     * (x, y, zoom)
     * */
    public static class TileDataInfo {
        int tileX;
        int tileY;
        int tileZoom;

        public TileDataInfo(int tileX, int tileY, int tileZoom) {
            this.tileX = tileX;
            this.tileY = tileY;
            this.tileZoom = tileZoom;
        }

        public int getTileX() {
            return tileX;
        }

        public int getTileY() {
            return tileY;
        }

        public int getTileZoom() {
            return tileZoom;
        }

        @Override
        public String toString() {
            return "TileDataInfo{" +
                    "tileX=" + tileX +
                    ", tileY=" + tileY +
                    ", tileZoom=" + tileZoom +
                    '}';
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            TileDataInfo that = (TileDataInfo) o;
            return tileX == that.tileX && tileY == that.tileY && tileZoom == that.tileZoom;
        }

        @Override
        public int hashCode() {
            return Objects.hash(tileX, tileY, tileZoom);
        }
    }
}
