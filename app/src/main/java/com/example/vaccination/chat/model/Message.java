package com.example.vaccination.chat.model;
//nguyen huu hiep
import com.google.firebase.firestore.ServerTimestamp;
import java.util.Date;

public class Message {
    private String content;
    private String senderId;
    private String receiverId;
    private boolean seen;
    private String type;

    @ServerTimestamp
    private Date timestamp;


    public Message() {
    }

    public Message(String content, String senderId, String receiverId, String type) {
        this.content = content;
        this.senderId = senderId;
        this.receiverId = receiverId;
        this.type = type;
        this.seen = false;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getSenderId() {
        return senderId;
    }

    public void setSenderId(String senderId) {
        this.senderId = senderId;
    }

    public String getReceiverId() {
        return receiverId;
    }

    public void setReceiverId(String receiverId) {
        this.receiverId = receiverId;
    }

    public boolean isSeen() {
        return seen;
    }

    public void setSeen(boolean seen) {
        this.seen = seen;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Date getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Date timestamp) {
        this.timestamp = timestamp;
    }
}