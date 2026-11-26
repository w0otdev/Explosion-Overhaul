package com.vinlanx.explosionoverhaul.client;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

public final class SoundEngineAudioQueue {
   private static final Queue<Runnable> QUEUE = new ConcurrentLinkedQueue<>();

   private SoundEngineAudioQueue() {
   }

   public static void enqueueAudio(Runnable task) {
      if (task != null) {
         if (isSoundThread()) {
            try {
               task.run();
            } catch (Throwable t) {
               t.printStackTrace();
            }
            drainNow();
         } else {
            QUEUE.offer(task);
         }
      }
   }

   public static void drainNow() {
      if (isSoundThread()) {
         Runnable next;
         while ((next = QUEUE.poll()) != null) {
            try {
               next.run();
            } catch (Throwable t) {
               t.printStackTrace();
            }
         }
      }
   }

   private static boolean isSoundThread() {
      return "Sound engine".equals(Thread.currentThread().getName());
   }
}
