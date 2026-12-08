package com.example.christmas.mail;

public interface MailSender {

    EmailDelivery send(CardEmail email);
}
