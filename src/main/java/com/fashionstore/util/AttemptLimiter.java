package com.fashionstore.util;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.function.LongSupplier;

/** Bounded per-key fixed-window limiter for a single application instance. */
public final class AttemptLimiter {
    private record Window(long started,int count){}
    private final Map<String,Window> windows=new HashMap<>();
    private final int limit,capacity;
    private final long duration;
    private final LongSupplier clock;
    public AttemptLimiter(int limit,int capacity,Duration duration){this(limit,capacity,duration,System::nanoTime);}
    public AttemptLimiter(int limit,int capacity,Duration duration,LongSupplier clock){
        if(limit<1||capacity<1||duration.isZero()||duration.isNegative())throw new IllegalArgumentException();
        this.limit=limit;this.capacity=capacity;this.duration=duration.toNanos();this.clock=clock;
    }
    // Trả lại một lượt, dùng khi đăng nhập thành công để chỉ lần sai mới bị đếm.
    public synchronized void release(String key){
        Window w=windows.get(key);
        if(w!=null&&w.count()>0)windows.put(key,new Window(w.started(),w.count()-1));
    }
    public synchronized boolean allow(String key){
        if(key==null||key.length()>128)return false;
        long now=clock.getAsLong();
        Window w=windows.get(key);
        if(w!=null && now-w.started()<duration){
            if(w.count()>=limit)return false;
            windows.put(key,new Window(w.started(),w.count()+1));return true;
        }
        if(w==null&&windows.size()>=capacity){
            windows.entrySet().removeIf(e->now-e.getValue().started()>=duration);
            if(windows.size()>=capacity)return false;
        }
        windows.put(key,new Window(now,1));return true;
    }
}
