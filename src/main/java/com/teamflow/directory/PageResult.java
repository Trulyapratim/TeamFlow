package com.teamflow.directory;

import org.springframework.data.domain.*;
import java.util.*;

public record PageResult<T>(List<T> content,int page,int size,long totalElements,
                            int totalPages,boolean first,boolean last){
    static <T> PageResult<T> from(Page<T> p){
        return new PageResult<>(p.getContent(),p.getNumber(),p.getSize(),p.getTotalElements(),
                p.getTotalPages(),p.isFirst(),p.isLast());
    }

    static Pageable request(int page,int size,String sort,Set<String> allowed,String... keys){
        String[] parts=sort.split(",",-1);
        if(page<0 || size<1 || size>100 || (long)page*size>Integer.MAX_VALUE ||
                parts.length>2 || !allowed.contains(parts[0])) throw new IllegalArgumentException();
        var direction=parts.length==1?Sort.Direction.ASC:Sort.Direction.fromString(parts[1]);
        Sort order=Sort.by(direction,parts[0]);
        for(String key:keys) if(!key.equals(parts[0])) order=order.and(Sort.by(key));
        return PageRequest.of(page,size,order);
    }
}
