package dev.hungg.data;

public final class DataException extends RuntimeException {
   public DataException(String message) {
      super(message, null, false, false);
   }
}
