package com.learnhub.mail;

/** An e-mail ready to send: plain text for every client, HTML for the others. */
public record Email(String to, String subject, String text, String html) {
}
