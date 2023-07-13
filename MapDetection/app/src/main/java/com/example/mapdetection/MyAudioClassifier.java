package com.example.mapdetection;

import android.media.AudioRecord;
import android.os.SystemClock;
import android.util.Log;

import org.tensorflow.lite.support.audio.TensorAudio;
import org.tensorflow.lite.task.audio.classifier.Classifications;
import org.tensorflow.lite.task.audio.classifier.AudioClassifier;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

public class MyAudioClassifier {
    public static AudioClassifier classifier; // audio classifier, it use a model
    public static String currentModel =  "yamnet.tflite"; // model used by the classifier
    public static TensorAudio tensorAudio; // input data to classify
    public static AudioRecord recorder; // audio registration
    static ScheduledThreadPoolExecutor executor;
    static float overlap = 0.5f;
    static List<Classifications> classificationsList;


    public static void startAudioClassification() {
        classificationsList = new ArrayList<>();
        if (recorder.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING) {
            return;
        }

        recorder.startRecording();
        executor = new ScheduledThreadPoolExecutor(1);

        // Each model will expect a specific audio recording length. This formula calculates that
        // length using the input buffer size and tensor format sample rate.
        // For example, YAMNET expects 0.975 second length recordings.
        // This needs to be in milliseconds to avoid the required Long value dropping decimals.
        float lengthInMilliSeconds = ((classifier.getRequiredInputBufferSize() * 1.0f) /
                classifier.getRequiredTensorAudioFormat().getSampleRate()) * 1000;

        long interval = (long) (lengthInMilliSeconds * (1 - overlap));

        executor.scheduleAtFixedRate(
                classifyRunnable,
                0,
                interval,
                TimeUnit.MILLISECONDS);
    }


    private static Runnable classifyRunnable = new Runnable() {
        @Override
        public void run() {
            classifyAudio();
        }
    };


    private static void classifyAudio() {
        tensorAudio.load(recorder); // transform the audio registered into data to classify
        long inferenceTime = SystemClock.uptimeMillis();
        List<Classifications> output = classifier.classify(tensorAudio); // classify data
        Log.d("RESULT", String.valueOf(output));
        classificationsList.add(output.get(0)); // add data classified to list
    }


    public static void stopAudioClassification() {
        recorder.stop();
        executor.shutdownNow();
    }


    public static List<Classifications> getClassificationsList() {
        return classificationsList;
    }
}
