package com.itheima.ragcommon.ThreadLocal;


import com.itheima.ragcommon.pojo.User;

import java.util.Optional;

//把当前登录的用户信息用Threadlocal存储
public class UserData {
    private static final ThreadLocal<User> USER_DATA = new ThreadLocal<>();

    //取出用户信息,这里调用Optional创建了一个对象来包裹User
    public static Optional<User> getUserData() {
        return Optional.ofNullable(USER_DATA.get());
    }

    //存入用户信息
    public static void setUserData(User user) {
        USER_DATA.set(user);
    }

    //清楚当前线程中的用户信息,因为线程是重复使用的
    public static void cleanUserDate() {
        USER_DATA.remove();
    }

}
