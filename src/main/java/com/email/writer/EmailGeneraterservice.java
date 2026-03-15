package com.email.writer;

import org.springframework.stereotype.Service;

@Service
public class EmailGeneraterservice {
    public String generateEmailReply(EmailRequest emailRequest) {
         String prompt=builtPrompt(emailRequest);
         String requestBody=String.format("""
                 {
                     "contents": [
                       {
                         "parts": [
                           {
                             "text": "%s"
                           }
                         ]
                       }
                     ]
                   }
                 """,prompt);

    }

    private String builtPrompt(EmailRequest emailRequest) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("Generate a professional email reply for the following email:");
        if(emailRequest.getTone()!=null&& !emailRequest.getTone.isEmpty())
        {
            prompt.append("Use a").append(emailRequest.getTone()).append(" tone ");
        }
        prompt.append("Orginial Email: \n").append(emailRequest.getEmailContent());
        return prompt.toString();
    }
}
