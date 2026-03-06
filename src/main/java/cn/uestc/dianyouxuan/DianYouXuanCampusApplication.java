package cn.uestc.dianyouxuan;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

@EnableAspectJAutoProxy(exposeProxy = true)
@MapperScan("cn.uestc.dianyouxuan.mapper")
@SpringBootApplication
public class DianYouXuanCampusApplication {

    public static void main(String[] args) {
        SpringApplication.run(DianYouXuanCampusApplication.class, args);
    }

}






