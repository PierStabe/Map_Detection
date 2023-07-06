package com.example.mapdetection;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Point;
import android.graphics.Rect;
import android.location.Location;
import android.util.Log;

import com.example.mapdetection.model.entities.AudioIcon;
import com.example.mapdetection.model.entities.DbData;
import com.example.mapdetection.model.entities.MeasurementDescription;
import com.google.android.gms.maps.model.Tile;
import com.google.android.gms.maps.model.TileProvider;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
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
    static Map<TileDataInfo, Double[]> tilesList;
    private int indexSum = 0;
    private int indexCount = 1;
    private final int zoomMin = 5;
    private boolean dataInRange = false;
    private int actualZoom = 12; // zoom when app is opened
    private static int gridSize = 4;
    String X_MEASUREMENTS_KEY = MainActivity.getX_MEASUREMENTS_KEY();


    public MyTileProvider(Context context, List<? extends DbData> dataList, String signalName, MainActivityInterface mainActivityInterface) {
        this.dataList = dataList;
        this.mainActivityInterface = mainActivityInterface;
        this.signalName = signalName;
        this.tilesList = new HashMap<>();
        this.tileCache = new HashMap<>();

        // Sort data in the dataList, so that the data are in descending order by dateTime val
        Collections.sort(dataList, DbData.comparator);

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

    public MyTileProvider(Context context, List<? extends DbData> dataList) {
        this.dataList = dataList;
        this.tilesList = new HashMap<>();
        this.tileCache = new HashMap<>();

        // Sort data in the dataList, so that the data are in descending order by dateTime val
        Collections.sort(dataList, DbData.comparator);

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
    public void splitDataInRange(int zoom) {

        Log.d("DATA IN LIST", "" + dataList.size());
        for(DbData data : dataList) {

            double dataRegistered = data.getVal();
            // convert geographic coordinates into meters and get (x,y) of the Tile
            double convertedLat = inMetersLatCoordinate(data.getLat());
            double convertedLng = inMetersLngCoordinate(data.getLng());

            /** data in dataList are ordered by DateTime,
             * so in tilesList there is the Tile with dateTime of the last measurement **/
            TileDataInfo tileFound = getSubTileByCoordinate(convertedLng, convertedLat, zoom, data.getDateTime());

            if(tilesList.containsKey(tileFound)) {
                Log.d("TILE already in list", tileFound.toString() + " - VAL: " + dataRegistered);

                /** check how many measurements are saved for this area:
                 * use only the last X measurements of each area to Color the Map **/

                Double[] tileData = tilesList.get(tileFound);

                // get max val from preferences
                SharedPreferences sharedPreferences = MainActivity.getSharedPreferences();
                int maxVal = Integer.parseInt((sharedPreferences.getString(X_MEASUREMENTS_KEY, "5")));
                //Log.d("PREFERENCES - TILE PROVIDER", "X val: " + maxVal);
                if(tileData[indexCount] < maxVal) {
                    tileData[indexSum] += dataRegistered;
                    tileData[indexCount] += 1;
                    tilesList.put(tileFound, tileData);
                } else {
                    Log.d("DATA NOT ADDED", "datetime: " + data.getDateTime() + " - alredy X val in this area");
                }

            } else {
                Double[] tileData = new Double[2];
                tileData[indexSum] = dataRegistered;
                tileData[indexCount] = 1.0;
                tilesList.put(tileFound, tileData);
                Log.d("TILE added to list", tileFound.toString() + " - VAL: " + dataRegistered);
            }
        }

    }


    /**
     * for each AudioIcon, get the Tile correspondent
     * in tilesList: match every Tile with its AudioIcons,
     * save for each tile only the last AudioIcon
     * */
    public static List<AudioIcon> matchIconsWithTiles(List<AudioIcon> audioIconList, int zoom) {

        Map<TileDataInfo, AudioIcon> audioIconMap = new HashMap<>();
        List<AudioIcon> iconToShow = new ArrayList<>();

        Log.d("MY TILE PROVIDER", "AUDIO ICON IN LIST: " + audioIconList.size());
        for(AudioIcon audioIcon : audioIconList) {

            // convert geographic coordinates into meters and get (x,y) of the Tile
            double convertedLat = inMetersLatCoordinate(audioIcon.getLat());
            double convertedLng = inMetersLngCoordinate(audioIcon.getLng());

            /** data in dataList are ordered by DateTime,
             * so in tilesList there is the Tile with dateTime of the last measurement **/
            TileDataInfo tileFound = getSubTileByCoordinate(convertedLng, convertedLat, zoom, audioIcon.getDateTime());

            if(audioIconMap.containsKey(tileFound)) {
                // do not add another AudioIcon to this Tile
                Log.d("AUDIO ICON NOT ADDED", tileFound.toString() + " - AUDIO: " + audioIcon.getType());

            } else {
                audioIconMap.put(tileFound, audioIcon);
                Log.d("NEW TILE with AUDIO ICON", tileFound.toString() + " - AUDIO: " + audioIcon.getType());
            }
        }

        for(TileDataInfo tile : audioIconMap.keySet()){
            iconToShow.add(audioIconMap.get(tile));
        }
        return iconToShow;
    }


    /**
     * for each MeasurementDescription, get the Tile correspondent
     * in tilesList: match every Tile with its MeasurementDescriptions,
     * save for each tile only the last MeasurementDescription
     * */
    public static List<MeasurementDescription> matchDescriptionIconsWithTiles(List<MeasurementDescription> measurementDescriptionList, int zoom) {

        Map<TileDataInfo, MeasurementDescription> measurementDescriptionMap = new HashMap<>();
        List<MeasurementDescription> iconToShow = new ArrayList<>();

        Log.d("MY TILE PROVIDER", "MEASUREMENT DESCRIPTIONS IN LIST: " + measurementDescriptionList.size());
        for(MeasurementDescription measurementDescription : measurementDescriptionList) {

            // convert geographic coordinates into meters and get (x,y) of the Tile
            double convertedLat = inMetersLatCoordinate(measurementDescription.getLat());
            double convertedLng = inMetersLngCoordinate(measurementDescription.getLng());

            /** data in dataList are ordered by DateTime,
             * so in tilesList there is the Tile with dateTime of the last measurement **/
            TileDataInfo tileFound = getSubTileByCoordinate(convertedLng, convertedLat, zoom, measurementDescription.getDateTime());

            if(measurementDescriptionMap.containsKey(tileFound)) {
                // do not add another AudioIcon to this Tile
                Log.d("DESCRIPTION ICON NOT ADDED", tileFound.toString() + " - DESCRIPTION: " + measurementDescription.getType());

            } else {
                measurementDescriptionMap.put(tileFound, measurementDescription);
                Log.d("NEW TILE with DESCRIPTION ADDED", tileFound.toString() + " - DESCRIPTION: " + measurementDescription.getType());
            }
        }

        for(TileDataInfo tile : measurementDescriptionMap.keySet()) {
            iconToShow.add(measurementDescriptionMap.get(tile));
        }
        return iconToShow;
    }


    @Override
    public Tile getTile(int x, int y, int zoom) {
        Bitmap coordTile = null;
        int color = Color.TRANSPARENT;

        if(actualZoom != zoom && zoom > zoomMin) {
            dataInRange = false;
        }

        // match data and color tiles only for zoom > 5
        // splitDataInRange() is called only one time X zoom level, not for every tile
        if(zoom > zoomMin && !dataInRange) {
            dataInRange = true;
            splitDataInRange(zoom);
        }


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

        // in every Tile, create a Grid [gridSize:gridSize]
        if(zoom > zoomMin) {
            for (int row = 0; row < gridSize; row++) {
                for (int col = 0; col < gridSize; col++) {

                    // (x, y) of the subCell
                    int xSubCell = x * gridSize + col;
                    int ySubCell = y * gridSize + row;

                    TileDataInfo actualTile = new TileDataInfo(xSubCell, ySubCell, zoom, null);

                    //if the current Tile has measurements, calculate the Average Val of measurements and Get the relative Color
                    if(tilesList.containsKey(actualTile)) {
                        Double[] dataVal = tilesList.get(actualTile);
                        Log.d("DRAW TILE", actualTile + " - num of vals: " + dataVal[indexCount] + " - sum: " + dataVal[indexSum]);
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
     * Get the DateTime of the Last Measurements taken in the Tile of the currentLocation
     * **/
    public static Date getLastDateOfTile(Location currentLocation, int zoom) {
        // convert geographic coordinates into meters and get (x,y) of the Tile
        double convertedLat = inMetersLatCoordinate(currentLocation.getLatitude());
        double convertedLng = inMetersLngCoordinate(currentLocation.getLongitude());

        TileDataInfo tileFound = MyTileProvider.getSubTileByCoordinate(convertedLng, convertedLat, zoom, null);
        Log.d("TILE FOUND", tileFound.toString());

        // search this tile in TileList
        for(TileDataInfo tile : tilesList.keySet()) {
            if(tile.equals(tileFound)) {
                //Log.d("LAST DATE TIME", String.valueOf(tile.getLastDateTime()));
                return tile.getLastDateTime();
            }
        }
        return null;

    }


    public Date getLastDateOfTileStatic(Location currentLocation, int zoom) {
        // convert geographic coordinates into meters and get (x,y) of the Tile
        double convertedLat = inMetersLatCoordinate(currentLocation.getLatitude());
        double convertedLng = inMetersLngCoordinate(currentLocation.getLongitude());

        TileDataInfo tileFound = MyTileProvider.getSubTileByCoordinate(convertedLng, convertedLat, zoom, null);
        Log.d("TILE FOUND", tileFound.toString());

        // search this tile in TileList
        for(TileDataInfo tile : tilesList.keySet()) {
            if(tile.equals(tileFound)) {
                //Log.d("LAST DATE TIME", String.valueOf(tile.getLastDateTime()));
                return tile.getLastDateTime();
            }
        }
        return null;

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
    public static TileDataInfo getSubTileByCoordinate(double pointX, double pointY, int zoomLevel, Date date) {
        double tileDim = MAP_SIZE / Math.pow(2d, zoomLevel);
        tileDim = tileDim / gridSize;
        Log.d("TILE DIM", String.valueOf(tileDim) + " metri");

        int tileX = (int) ((pointX - TILES_ORIGIN[0]) / tileDim);
        int tileY = (int) ((TILES_ORIGIN[1] - pointY) / tileDim);


        return new TileDataInfo(tileX, tileY, zoomLevel, date);
    }


    /**
     * Class that represent a Tile
     * (x, y, zoom)
     * */
    public static class TileDataInfo {
        int tileX;
        int tileY;
        int tileZoom;
        Date lastDateTime;

        public TileDataInfo(int tileX, int tileY, int tileZoom, Date lastDateTime) {
            this.tileX = tileX;
            this.tileY = tileY;
            this.tileZoom = tileZoom;
            this.lastDateTime = lastDateTime;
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

        public Date getLastDateTime() {
            return lastDateTime;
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
