package com.govai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.govai.entity.RagChunk;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface RagChunkMapper extends BaseMapper<RagChunk> {

    @Select("SELECT * FROM rag_chunk WHERE document_id = #{documentId} ORDER BY chunk_index")
    List<RagChunk> selectByDocumentId(Long documentId);
}
