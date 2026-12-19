sub init()
    m.menu = m.top.findNode("menu")
    m.status = m.top.findNode("status")
    m.host = ""
    m.code = ""
    m.modes = ["bid", "code", "trivia"]
    m.modeIndex = 0
    m.menu.observeField("buttonSelected", "choose")
    m.menu.setFocus(true)
    refresh()
end sub

sub refresh()
    m.status.text = "Host: " + m.host + "   Room: " + m.code + "   Game: " + m.modes[m.modeIndex]
end sub

sub choose()
    choice = m.menu.buttonSelected
    if choice = 0 or choice = 1
        m.edit = choice
        d = CreateObject("roSGNode", "KeyboardDialog")
        d.title = "Enter host IPv4 address"
        d.text = m.host
        if choice = 1
            d.title = "Enter six-digit room code"
            d.text = m.code
        end if
        d.buttons = ["Save", "Cancel"]
        d.observeField("buttonSelected", "saveEntry")
        m.top.dialog = d
    else if choice = 2
        m.modeIndex = (m.modeIndex + 1) mod 3
        refresh()
    else if choice = 3
        ip = CreateObject("roRegex", "^([0-9]{1,3}\.){3}[0-9]{1,3}$", "")
        code = CreateObject("roRegex", "^[0-9]{6}$", "")
        valid = ip.isMatch(m.host) and code.isMatch(m.code)
        if valid
            for each part in m.host.split(".")
                if val(part) > 255 then valid = false
            end for
        end if
        if valid
            startRoom()
        else
            m.status.text = "Enter a valid IPv4 address and six-digit room code."
        end if
    end if
end sub

sub saveEntry()
    d = m.top.dialog
    if d = invalid then return
    if d.buttonSelected = 0
        if m.edit = 0
            m.host = d.text.trim()
        else
            m.code = d.text.trim()
        end if
    end if
    d.close = true
    refresh()
end sub

sub startRoom()
    if m.poll <> invalid then m.poll.control = "STOP"
    m.poll = CreateObject("roSGNode", "RoomPoll")
    m.poll.url = "http://" + m.host + ":8080/tv-state.json?mode=" + m.modes[m.modeIndex] + "&code=" + m.code
    m.poll.observeField("snapshot", "renderSnapshot")
    m.status.text = "Connecting..."
    m.poll.control = "RUN"
end sub

sub renderSnapshot()
    s = m.poll.snapshot
    if s = invalid then return
    if s.type = "error"
        m.status.text = s.message
        return
    end if
    title = m.top.findNode("gameTitle")
    body = m.top.findNode("gameBody")
    m.menu.visible = false
    m.status.visible = false
    title.visible = true
    body.visible = true
    lines = []
    if s.type = "state"
        a = s.state
        title.text = "AUCTION | " + a.phase
        if a.lot <> invalid then lines.push(a.lot.name)
        if a.high <> invalid then lines.push(a.high.name + " : " + a.high.amount.toStr() + " CC")
        if a.remaining <> invalid then lines.push(a.remaining.toStr() + " seconds")
        for each p in a.players
            lines.push(p.name + " : " + p.budget.toStr() + " CC")
        end for
    else if s.type = "code_state"
        title.text = "CODEWORDS | " + s.turn
        if s.winner <> invalid and s.winner <> "" then title.text = s.winner + " wins!"
        if s.clue <> invalid then lines.push(s.clue)
        row = ""
        i = 0
        for each card in s.cards
            label = card.name
            if card.open and card.color <> invalid then label = label + " (" + card.color + ")"
            row = row + label + "   "
            i = i + 1
            if i mod 5 = 0
                lines.push(row)
                row = ""
            end if
        end for
    else if s.type = "trivia_state"
        title.text = "TRIVIA"
        if s.question <> invalid then lines.push(s.question)
        i = 0
        for each option in s.options
            prefix = ""
            if s.revealed and s.correct = i then prefix = "CORRECT: "
            lines.push(prefix + option)
            i = i + 1
        end for
        for each p in s.players
            lines.push(p.name + " : " + p.score.toStr())
        end for
    end if
    body.text = lines.join(chr(10))
end sub

function onKeyEvent(key as String, press as Boolean) as Boolean
    if press and key = "back" and m.poll <> invalid
        m.poll.control = "STOP"
        m.poll = invalid
        m.top.findNode("gameTitle").visible = false
        m.top.findNode("gameBody").visible = false
        m.menu.visible = true
        m.status.visible = true
        m.menu.setFocus(true)
        refresh()
        return true
    end if
    return false
end function
