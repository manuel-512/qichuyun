package com.ruoyi.web.controller.tool;

import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;

@RestController
@RequestMapping("/tool/cos")
public class CosProxyController {

    @GetMapping("/proxy/**")
    public void proxyFile(HttpServletRequest request, HttpServletResponse response) throws Exception {
        String path = request.getRequestURI();
        String objectKey = path.substring(path.indexOf("/proxy/") + 7);

        String cosUrl = "https://qichuyun-audio1-1325642252.cos.ap-guangzhou.myqcloud.com/" + objectKey;

        try (InputStream in = URI.create(cosUrl).toURL().openStream();
             OutputStream out = response.getOutputStream()) {

            response.setContentType("audio/wav");
            response.setHeader("Content-Disposition", "inline");

            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = in.read(buffer)) != -1) {
                out.write(buffer, 0, bytesRead);
            }
        }
    }
}
