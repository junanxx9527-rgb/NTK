package com.campushub.auth;

import com.campushub.common.error.ForbiddenException;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/** 把 {@link JwtAuthInterceptor} 写入的 userId 解析为 @CurrentUser Long 参数。 */
public class CurrentUserArgumentResolver implements HandlerMethodArgumentResolver {

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(CurrentUser.class)
                && Long.class.equals(parameter.getParameterType());
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mav,
                                  NativeWebRequest req, WebDataBinderFactory binder) {
        Object userId = req.getAttribute(JwtAuthInterceptor.ATTR_USER_ID, RequestAttributes.SCOPE_REQUEST);
        if (userId == null) throw new ForbiddenException("未认证");
        return userId;
    }
}
