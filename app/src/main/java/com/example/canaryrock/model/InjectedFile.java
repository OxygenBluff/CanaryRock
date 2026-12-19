package com.example.canaryrock.model;

import java.util.Date;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
public class InjectedFile {
    //Firebase NEEDS an empty constructor !! -> Deserialization
    //Default values in Lombok -> Builder.Default !!

    //Rq: RequiredArgs constructor -> ONLY final fields will be included in the constructor
    //also @NonNull

    @Builder.Default
    private String id = UUID.randomUUID().toString();

    private String fileUri;
    private String folderUri;
    private String fileName;
    private String extension;

    @Builder.Default
    private Date createdAt = new Date();    
    //TODO -> Firebase date instead ?

    @Builder.Default
    private int accessCounter = 0;

    private Date lastAccessedAt;

    @Builder.Default
    private boolean monitoringActive = true;

    //+ template ID;
    private String templateId; // NULL = custom content

    //Methods -> Detach from monitored state + record the access
    public void detachFromMonitoring(){
        this.monitoringActive=false;
    }

    //path for the observer..
    private String filePath;

    //Which app guess
    private String lastAccessedBy;

    //location -> perspectives
    private String lastAccessedLocation;

    public void recordAccess(Date accessTime){
        if(this.monitoringActive){
            this.accessCounter++;
            this.lastAccessedAt= accessTime;
        }
    }

}
