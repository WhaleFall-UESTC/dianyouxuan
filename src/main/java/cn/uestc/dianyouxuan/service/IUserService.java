package cn.uestc.dianyouxuan.service;

import com.baomidou.mybatisplus.extension.service.IService;
import cn.uestc.dianyouxuan.dto.LoginFormDTO;
import cn.uestc.dianyouxuan.dto.Result;
import cn.uestc.dianyouxuan.entity.User;

import javax.servlet.http.HttpSession;

/**
 * <p>
 *  鏈嶅姟绫?
 * </p>
 *
 * @author 铏庡摜
 * @since 2021-12-22
 */
public interface IUserService extends IService<User> {

    Result sendCode(String phone, HttpSession session);

    Result login(LoginFormDTO loginFormDTO, HttpSession session);
}






