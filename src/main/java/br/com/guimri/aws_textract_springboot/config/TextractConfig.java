package br.com.guimri.aws_textract_springboot.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.textract.TextractClient;

@Configuration
public class TextractConfig {

    @Bean
    public TextractClient textractClient(@Value("${aws.region}") String region) {
        return TextractClient.builder()
                .region(Region.of(region))
                .build();
    }
}
