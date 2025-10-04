package com.atguigu.ssyx.product.service.impl;

import com.aliyun.oss.OSS;
import com.aliyun.oss.model.PutObjectRequest;
import com.aliyun.oss.model.PutObjectResult;
import com.atguigu.ssyx.product.config.AliyunProperties;
import com.atguigu.ssyx.product.service.FileUploadService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.UUID;

@Service
public class FileUploadServiceImpl implements FileUploadService {

    @Autowired
    private OSS ossClient;

    @Autowired
    private AliyunProperties aliyunProperties;

    //上传图片到阿里云OSS的桶中, 返回图片在桶中地址字符串
    @Override
    public String uploadFile(MultipartFile file) {
        try {
            //定义图片传入桶后的名字
            //SimpleDateFormat("yyyyMMdd").format(new Date()) 代表将当前时间以yyyyMMdd(年月日)形式格式化
            //UUID.randomUUID() 代表生成随机数, 保证生成图片名字的唯一性
            //file.getOriginalFilename() 代表获取该文件原始文件名(获取完整的文件名, 例如example.jpg, 那么获取的也是example.jpg)
            String filename = new SimpleDateFormat("yyyyMMdd").format(new Date()) +
                    "/" + UUID.randomUUID() + "-" + file.getOriginalFilename();

            //创建request对象
            //指定三个参数: 第一个, 上传oss桶的名字; 第二个: 上传文件后在桶中的命名; 第三个: 上传文件的输入流
            PutObjectRequest putObjectRequest =
                    new PutObjectRequest(aliyunProperties.getBucketname(),
                            filename,
                            file.getInputStream());
            //设置该属性返回response, 如果不设置, 返回的response为空
            putObjectRequest.setProcess("true");

            //调用ossClient的putObject方法, 上传图片, 返回result对象
            PutObjectResult result = ossClient.putObject(putObjectRequest);
            //打印返回的状态码(如果是200, 表示上传成功)
            System.out.println(result.getResponse().getStatusCode());

            //将图片在阿里云桶中地址返回
            return result.getResponse().getUri();
        } catch (Exception ce) {
            throw new RuntimeException();
        }
    }
}
