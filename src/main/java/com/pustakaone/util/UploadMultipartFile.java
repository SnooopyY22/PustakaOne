package com.pustakaone.util;
import com.vaadin.flow.component.upload.receivers.MemoryBuffer;
import org.springframework.web.multipart.MultipartFile;
import java.io.*; import java.nio.file.*;
public final class UploadMultipartFile implements MultipartFile {
 private final MemoryBuffer buffer; public UploadMultipartFile(MemoryBuffer buffer){this.buffer=buffer;}
 public String getName(){return "file";} public String getOriginalFilename(){return buffer.getFileName();} public String getContentType(){return "application/octet-stream";}
 public boolean isEmpty(){return buffer.getFileName()==null||buffer.getFileName().isBlank();}
 public long getSize(){try{return buffer.getInputStream().available();}catch(IOException e){return 0;}}
 public byte[] getBytes()throws IOException{return buffer.getInputStream().readAllBytes();}
 public InputStream getInputStream(){return buffer.getInputStream();}
 public void transferTo(File dest)throws IOException{Files.copy(getInputStream(),dest.toPath(),StandardCopyOption.REPLACE_EXISTING);}
}
