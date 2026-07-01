package com.ruoyi.web.controller.call;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.file.FileUploadUtils;
import com.ruoyi.common.config.RuoYiConfig;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.File;

/**
 * 通话录音上传
 */
@RestController
@RequestMapping("/api/call")
public class CallAudioController extends BaseController {

    /**
     * 上传录音文件
     */
    @PostMapping("/uploadAudio")
    public AjaxResult uploadAudio(@RequestParam("file") MultipartFile file) {
        try {
            // 保存文件
            String audioPath = RuoYiConfig.getProfile() + "/audio";
            File dir = new File(audioPath);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            String fileName = FileUploadUtils.upload(audioPath, file);
            String url = "/profile/audio/" + fileName;

            return AjaxResult.success("上传成功", url);
        } catch (Exception e) {
            return AjaxResult.error("上传失败：" + e.getMessage());
        }
    }
}
