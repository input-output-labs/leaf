package fr.iolabs.leaf.messenger.rooms.messages;

import fr.iolabs.leaf.LeafContext;
import fr.iolabs.leaf.common.ResourceResponses;
import fr.iolabs.leaf.common.pagination.ListWindow;
import fr.iolabs.leaf.common.annotations.MCPInclude;
import fr.iolabs.leaf.common.annotations.Scope;
import fr.iolabs.leaf.common.errors.NotFoundException;
import fr.iolabs.leaf.messenger.rooms.Room;
import fr.iolabs.leaf.messenger.rooms.LeafRoomController;
import fr.iolabs.leaf.messenger.rooms.RoomRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Random;

@RestController
@RequestMapping(path="/api/rooms/{roomId}")
public class LeafMessageController {
    private static final Random random = new Random();

    @Resource(name = "coreContext")
    private LeafContext coreContext;

    @Autowired
    private LeafRoomController roomController;

    @Autowired
    private RoomRepository roomRepository;

    @CrossOrigin
    @Scope("messenger:read")
    @MCPInclude(name = "messenger.messages", description = "Liste les messages d'un salon")
    @GetMapping(path="/messages")
    public fr.iolabs.leaf.common.pagination.PaginationResponse<Message> listAllMessages(
            @PathVariable String roomId,
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) Integer offset) {
        Room room = this.roomController.findRoomById(roomId);
        return ListWindow.apply(room.getMessages(), limit, offset);
    }

    @CrossOrigin
    @Scope("messenger:read")
    @MCPInclude(name = "messenger.message", description = "Lit un message d'un salon")
    @GetMapping(path="/messages/{messageId}")
    public Message findMessage(@PathVariable String roomId, @PathVariable String messageId) {
        Room room = this.roomController.findRoomById(roomId);

        Message foundMessage = null;

        for(Message message : room.getMessages()) {
            if (message.getId().equals(messageId)) {
                foundMessage = message;
            }
        }
        return foundMessage;
    }

    @CrossOrigin
    @Scope("messenger:write")
    @MCPInclude(name = "messenger.createMessage", description = "Envoie un message dans un salon")
    @PostMapping(path="/messages")
    public ResponseEntity<Message> createMessage(@PathVariable String roomId, @RequestBody Message from) {
        Room room = this.roomController.findRoomById(roomId);

        String messageId = room.getId() + this.coreContext.getAccount().getId() + System.currentTimeMillis() + Math.abs(random.nextInt());

        Message message = new Message();
        message.setContent(from.getContent());
        message.setAttachedFileUrl(from.getAttachedFileUrl());
        message.setId(messageId);
        message.setOwnerId(this.coreContext.getAccount().getId());
        message.setCreatedAt(java.time.ZonedDateTime.now(java.time.ZoneOffset.UTC));

        room.getMessages().add(message);

        this.roomRepository.save(room);

        return ResourceResponses.created(message.getId(), message);
    }

    @CrossOrigin
    @Scope("messenger:write")
    @MCPInclude(name = "messenger.updateMessage", description = "Met à jour un message")
    @PatchMapping(path = "/messages/{messageId}")
    public Message updateMessage(@PathVariable String roomId, @PathVariable String messageId, @RequestBody Message from) {
        Room room = this.roomController.findRoomById(roomId);

        Message modifiedMessage = null;

        for(Message message : room.getMessages()) {
            if (message.getId().equals(messageId)) {
                this.roomController.checkOwnership(message, this.coreContext.getAccount().getId());
                message.setContent(from.getContent());
                modifiedMessage = message;
            }
        }

        if (modifiedMessage == null) {
            throw new NotFoundException();
        }

        this.roomRepository.save(room);

        return modifiedMessage;
    }

    @CrossOrigin
    @Scope("messenger:write")
    @MCPInclude(name = "messenger.deleteMessage", description = "Supprime un message")
    @DeleteMapping(path = "/messages/{messageId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMessage(@PathVariable String roomId, @PathVariable String messageId) {
        Room room = this.roomController.findRoomById(roomId);

        Message messageToDelete = null;

        for(Message message : room.getMessages()) {
            if (message.getId().equals(messageId)) {
                this.roomController.checkOwnership(message, this.coreContext.getAccount().getId());
                messageToDelete = message;
            }
        }

        if (messageToDelete == null) {
            throw new NotFoundException();
        }

        room.getMessages().remove(messageToDelete);

        this.roomRepository.save(room);
    }
}
