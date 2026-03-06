package cn.uestc.dianyouxuan.utils;

public class RedisConstants {
    public static final String LOGIN_CODE_KEY = "login:code:";
    public static final Long LOGIN_CODE_TTL = 2L;
    public static final String LOGIN_USER_KEY = "login:token:";
    public static final Long LOGIN_USER_TTL = 30L;

    public static final Long CACHE_NULL_TTL = 2L;

    public static final Long CACHE_CAMPUS_SERVICE_TTL = 30L;
    public static final String CACHE_CAMPUS_SERVICE_KEY = "cache:campus-service:";

    public static final String LOCK_CAMPUS_SERVICE_KEY = "lock:campus-service:";
    public static final Long LOCK_CAMPUS_SERVICE_TTL = 10L;

    public static final String FLASH_ACTIVITY_STOCK_KEY = "activity:stock:";
    public static final String CAMPUS_POST_LIKED_KEY = "post:liked:";
    public static final String FEED_KEY = "feed:";
    public static final String CAMPUS_SERVICE_GEO_KEY = "campus-service:geo:";
    public static final String USER_SIGN_KEY = "sign:";

    public static final String CACHE_SERVICE_CATEGORY_LIST = "cache:service-category:list";
}






