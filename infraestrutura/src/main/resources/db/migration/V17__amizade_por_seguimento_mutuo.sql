UPDATE chat_conversa c
SET dm_ativa = EXISTS (
    SELECT 1 FROM seguimento s
    WHERE s.seguidor_id = c.dm_primeiro AND s.seguido_id = c.dm_segundo
) AND EXISTS (
    SELECT 1 FROM seguimento s
    WHERE s.seguidor_id = c.dm_segundo AND s.seguido_id = c.dm_primeiro
)
WHERE c.tipo = 'DM';

DROP TABLE amizade;
