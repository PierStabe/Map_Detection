package com.example.mapdetection.model;

import android.content.Context;
import android.provider.MediaStore;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.TypeConverters;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.example.mapdetection.model.dao.MyAudioIconDao;
import com.example.mapdetection.model.dao.MyLteDao;
import com.example.mapdetection.model.dao.MyNoiseDao;
import com.example.mapdetection.model.dao.MyWifiDao;
import com.example.mapdetection.model.entities.AudioIcon;
import com.example.mapdetection.model.entities.DateTypeConverter;
import com.example.mapdetection.model.entities.LteData;
import com.example.mapdetection.model.entities.NoiseData;
import com.example.mapdetection.model.entities.WifiData;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;


/**
 * MODEL: Room DATABASE
 * ref to the Room Database
 * **/

// exportSchema set to false to avoid DB migrations
@Database(entities = {WifiData.class, LteData.class, NoiseData.class, AudioIcon.class}, version = 6, exportSchema = false)
@TypeConverters(DateTypeConverter.class)
public abstract class MyRoomDb extends RoomDatabase {

    public abstract MyWifiDao myWifiDao();
    public abstract MyLteDao myLteDao();
    public abstract MyNoiseDao myNoiseDao();
    public abstract MyAudioIconDao myAudioIconDao();

    private static volatile MyRoomDb INSTANCE;


    private static final int nTHREADS = 4;
    // threadpool: num fisso di thread disponibili per l'app, ogni volta che un thread viene usato diviene non disponibile
    // quando l'esecuz di un thread termina torna disponile, se tutti i thread sono occupati l'op deve attendere
    // sono thread disponibili per eseguire operazioni sul db, ho max 4 thread in esecuzione in contemporaneo
    static final ExecutorService databaseWriteExecutor = Executors.newFixedThreadPool(nTHREADS);


    // callback executed when db is created the first time
    private static Callback myRoomDbCallback = new Callback() {

        @Override
        public void onCreate(@NonNull SupportSQLiteDatabase db) {
            super.onCreate(db);

            // operations executed in a separated thread (executed only the first time that the db is created)
            databaseWriteExecutor.execute(() -> {

                // get the Dao
                MyWifiDao wifiDao = INSTANCE.myWifiDao();
                MyLteDao lteDao = INSTANCE.myLteDao();
                MyNoiseDao noiseDao = INSTANCE.myNoiseDao();
                MyAudioIconDao audioIconDao = INSTANCE.myAudioIconDao();


                SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
                Date date = new Date();
                String formattedDate = dateFormat.format(date);
                String formattedTime = timeFormat.format(date);

                /*
                WifiData test1 = new WifiData(-100.0, 44.698993, 10.629686, date);
                WifiData test2 = new WifiData(-80.0, 44.7631, 10.5971, date);
                WifiData test3 = new WifiData(-90.0, 44.7639, 10.6744, date);
                // testing an insert of WifiData
                wifiDao.insertWifiData(test1);
                wifiDao.insertWifiData(test2);
                wifiDao.insertWifiData(test3);
                 */
            });
        }
    };


    // executed every time it is taken the db istance, so every time the app starts
    static MyRoomDb getDatabase(final Context context) {
        if (INSTANCE == null) {
            synchronized (MyRoomDb.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                                    MyRoomDb.class, "my_db")
                            .addCallback(myRoomDbCallback).build();
                }
            }
        }
        return INSTANCE;
    }

}

