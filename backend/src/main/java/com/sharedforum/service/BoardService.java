package com.sharedforum.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.sharedforum.common.ResultCode;
import com.sharedforum.common.exception.BusinessException;
import com.sharedforum.dto.BoardSaveRequest;
import com.sharedforum.entity.Board;
import com.sharedforum.entity.Post;
import com.sharedforum.mapper.BoardMapper;
import com.sharedforum.mapper.PostMapper;
import com.sharedforum.vo.BoardVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 板块服务。
 */
@Service
public class BoardService {

    private final BoardMapper boardMapper;
    private final PostMapper postMapper;

    public BoardService(BoardMapper boardMapper, PostMapper postMapper) {
        this.boardMapper = boardMapper;
        this.postMapper = postMapper;
    }

    public List<BoardVO> publicList() {
        return boardMapper.selectList(Wrappers.<Board>lambdaQuery()
                        .eq(Board::getStatus, 1)
                        .orderByAsc(Board::getSort)
                        .orderByAsc(Board::getId))
                .stream().map(this::toVO).toList();
    }

    public BoardVO detail(Long id) {
        Board board = boardMapper.selectById(id);
        if (board == null || (board.getStatus() != null && board.getStatus() != 1)) {
            throw new BusinessException(ResultCode.NOT_FOUND, "板块不存在");
        }
        return toVO(board);
    }

    public List<BoardVO> adminList() {
        return boardMapper.selectList(Wrappers.<Board>lambdaQuery()
                        .orderByAsc(Board::getSort)
                        .orderByAsc(Board::getId))
                .stream().map(this::toVO).toList();
    }

    @Transactional
    public BoardVO create(BoardSaveRequest request) {
        if (boardMapper.selectCount(Wrappers.<Board>lambdaQuery()
                .eq(Board::getName, request.getName())) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "板块名称已存在");
        }
        Board board = new Board();
        board.setName(request.getName());
        board.setDescription(request.getDescription());
        board.setIcon(request.getIcon());
        board.setSort(request.getSort() == null ? 0 : request.getSort());
        board.setPostCount(0);
        board.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        boardMapper.insert(board);
        return toVO(board);
    }

    @Transactional
    public BoardVO update(Long id, BoardSaveRequest request) {
        Board board = requireBoard(id);
        if (StringUtils.hasText(request.getName())
                && !request.getName().equals(board.getName())
                && boardMapper.selectCount(Wrappers.<Board>lambdaQuery()
                .eq(Board::getName, request.getName())
                .ne(Board::getId, id)) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "板块名称已存在");
        }
        if (StringUtils.hasText(request.getName())) {
            board.setName(request.getName());
        }
        board.setDescription(request.getDescription());
        board.setIcon(request.getIcon());
        if (request.getSort() != null) {
            board.setSort(request.getSort());
        }
        if (request.getStatus() != null) {
            board.setStatus(request.getStatus());
        }
        boardMapper.updateById(board);
        return toVO(board);
    }

    @Transactional
    public void updateStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "板块状态不合法");
        }
        Board board = requireBoard(id);
        board.setStatus(status);
        boardMapper.updateById(board);
    }

    @Transactional
    public void delete(Long id) {
        Board board = requireBoard(id);
        long count = postMapper.selectCount(Wrappers.<Post>lambdaQuery()
                .eq(Post::getBoardId, id)
                .ne(Post::getStatus, 4));
        if (count > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "板块下存在帖子，无法删除");
        }
        boardMapper.deleteById(board.getId());
    }

    public Board requireBoard(Long id) {
        Board board = boardMapper.selectById(id);
        if (board == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "板块不存在");
        }
        return board;
    }

    public BoardVO toVO(Board board) {
        BoardVO vo = new BoardVO();
        vo.setId(board.getId());
        vo.setName(board.getName());
        vo.setDescription(board.getDescription());
        vo.setIcon(board.getIcon());
        vo.setPostCount(board.getPostCount());
        vo.setSort(board.getSort());
        vo.setStatus(board.getStatus());
        vo.setCreatedAt(board.getCreatedAt());
        return vo;
    }
}
