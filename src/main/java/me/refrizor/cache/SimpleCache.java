package me.refrizor.cache;

public interface SimpleCache<T,V> {
  T get(V value);
  boolean contains(V value);
  void put(T value);
  void remove(V value);
  void clear();
}
