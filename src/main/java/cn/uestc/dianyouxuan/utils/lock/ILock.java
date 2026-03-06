package cn.uestc.dianyouxuan.utils.lock;

public interface ILock {

    boolean tryLock(long timeoutSec);

    void unlock();
}






